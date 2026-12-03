package com.example.data.mikrotik

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

data class HotspotFtpUploadProgress(
    val currentIndex: Int,
    val totalFiles: Int,
    val currentFileName: String
)

data class HotspotFtpUploadResult(
    val isSuccess: Boolean,
    val uploadedCount: Int,
    val totalCount: Int,
    val failedFiles: List<String> = emptyList(),
    val errorMessage: String? = null
)

data class HotspotRouterEnvSnapshot(
    val isSuccess: Boolean,
    val ftpEnabled: Boolean = false,
    val ftpPort: Int = 21,
    val profiles: List<Map<String, String>> = emptyList(),
    val filesInRouter: List<Map<String, String>> = emptyList(),
    val errorMessage: String? = null
)

object MikroTikFtpUploader {

    private data class FtpReply(val code: Int, val message: String)

    suspend fun uploadDirectory(
        host: String,
        ftpPort: Int,
        username: String,
        password: String,
        remoteDir: String,
        localRootDir: File,
        onProgress: (HotspotFtpUploadProgress) -> Unit = {}
    ): HotspotFtpUploadResult = uploadFilesList(
        host = host,
        ftpPort = ftpPort,
        username = username,
        password = password,
        remoteDir = remoteDir,
        localRootDir = localRootDir,
        filesToUpload = if (localRootDir.exists() && localRootDir.isDirectory) {
            localRootDir.walkTopDown()
                .filter { it.isFile && !it.name.startsWith(".") }
                .sortedBy { it.relativeTo(localRootDir).path }
                .toList()
        } else emptyList(),
        onProgress = onProgress
    )

    suspend fun uploadSpecificFiles(
        host: String,
        ftpPort: Int,
        username: String,
        password: String,
        remoteDir: String,
        localRootDir: File,
        relativePaths: List<String>,
        onProgress: (HotspotFtpUploadProgress) -> Unit = {}
    ): HotspotFtpUploadResult {
        val list = relativePaths.mapNotNull { rel ->
            val f = File(localRootDir, rel.trimStart('/'))
            if (f.exists() && f.isFile) f else null
        }
        return uploadFilesList(
            host = host,
            ftpPort = ftpPort,
            username = username,
            password = password,
            remoteDir = remoteDir,
            localRootDir = localRootDir,
            filesToUpload = list,
            onProgress = onProgress
        )
    }

    private suspend fun uploadFilesList(
        host: String,
        ftpPort: Int,
        username: String,
        password: String,
        remoteDir: String,
        localRootDir: File,
        filesToUpload: List<File>,
        onProgress: (HotspotFtpUploadProgress) -> Unit = {}
    ): HotspotFtpUploadResult = withContext(Dispatchers.IO) {
        if (!localRootDir.exists() || !localRootDir.isDirectory) {
            return@withContext HotspotFtpUploadResult(
                isSuccess = false,
                uploadedCount = 0,
                totalCount = 0,
                errorMessage = "مجلد صفحة الدخول غير موجود محلياً"
            )
        }

        if (filesToUpload.isEmpty()) {
            return@withContext HotspotFtpUploadResult(
                isSuccess = false,
                uploadedCount = 0,
                totalCount = 0,
                errorMessage = "لا توجد ملفات صالحة للرفع داخل المجلد"
            )
        }

        val baseSegments = remoteDir
            .replace('\\', '/')
            .trim()
            .trim('/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }

        var controlSocket: Socket? = null
        try {
            controlSocket = Socket()
            controlSocket.soTimeout = 25000
            controlSocket.connect(InetSocketAddress(host.trim(), ftpPort), 15000)

            val reader = BufferedReader(InputStreamReader(controlSocket.getInputStream(), Charsets.ISO_8859_1))
            val writer = BufferedWriter(OutputStreamWriter(controlSocket.getOutputStream(), Charsets.ISO_8859_1))

            val greeting = readFtpReply(reader)
            if (greeting.code !in 200..299) {
                return@withContext HotspotFtpUploadResult(
                    isSuccess = false,
                    uploadedCount = 0,
                    totalCount = filesToUpload.size,
                    errorMessage = "استجابة FTP غير متوقعة: ${greeting.message}"
                )
            }

            val userReply = sendCommand(writer, reader, "USER ${username.trim()}")
            if (userReply.code == 331 || userReply.code == 332) {
                val passReply = sendCommand(writer, reader, "PASS $password")
                if (passReply.code !in 200..299) {
                    return@withContext HotspotFtpUploadResult(
                        isSuccess = false,
                        uploadedCount = 0,
                        totalCount = filesToUpload.size,
                        errorMessage = "فشل مصادقة FTP (${passReply.code}): تحقق من اسم المستخدم وكلمة المرور"
                    )
                }
            } else if (userReply.code !in 200..299) {
                return@withContext HotspotFtpUploadResult(
                    isSuccess = false,
                    uploadedCount = 0,
                    totalCount = filesToUpload.size,
                    errorMessage = "فشل تسجيل دخول FTP: ${userReply.message}"
                )
            }

            sendCommand(writer, reader, "TYPE I")
            if (!ensureAndCwdFromRoot(writer, reader, baseSegments)) {
                return@withContext HotspotFtpUploadResult(
                    isSuccess = false,
                    uploadedCount = 0,
                    totalCount = filesToUpload.size,
                    errorMessage = "تعذر إنشاء أو فتح المجلد [$remoteDir] على الراوتر (تحقق من مساحة التخزين أو اسم flash/hotspot)"
                )
            }

            var uploaded = 0
            val failed = mutableListOf<String>()
            val resolvedHost = controlSocket.inetAddress?.hostAddress ?: host.trim()

            filesToUpload.forEachIndexed { index, file ->
                val relPath = file.relativeTo(localRootDir).path.replace('\\', '/')
                onProgress(
                    HotspotFtpUploadProgress(
                        currentIndex = index + 1,
                        totalFiles = filesToUpload.size,
                        currentFileName = relPath
                    )
                )

                val relSegments = relPath.split('/').filter { it.isNotBlank() }
                val subDirs = if (relSegments.size > 1) relSegments.dropLast(1) else emptyList()
                val fileName = relSegments.last()

                val dirOk = ensureAndCwdFromRoot(writer, reader, baseSegments + subDirs)
                if (!dirOk) {
                    failed.add(relPath)
                    return@forEachIndexed
                }

                val storedOk = uploadSingleFile(
                    writer = writer,
                    reader = reader,
                    fallbackHost = resolvedHost,
                    remoteFileName = fileName,
                    localFile = file
                )
                if (storedOk) uploaded++ else failed.add(relPath)
            }

            try { sendCommand(writer, reader, "QUIT") } catch (_: Exception) {}

            HotspotFtpUploadResult(
                isSuccess = uploaded > 0 && failed.isEmpty(),
                uploadedCount = uploaded,
                totalCount = filesToUpload.size,
                failedFiles = failed,
                errorMessage = when {
                    uploaded == 0 -> "تعذر رفع الملفات عبر FTP إلى [$remoteDir]"
                    failed.isNotEmpty() -> "تم رفع $uploaded ملف وفشل ${failed.size}: ${failed.take(3).joinToString(", ")}"
                    else -> null
                }
            )
        } catch (e: Exception) {
            HotspotFtpUploadResult(
                isSuccess = false,
                uploadedCount = 0,
                totalCount = filesToUpload.size,
                errorMessage = "خطأ FTP على المنفذ $ftpPort: ${e.localizedMessage ?: "تأكد من تفعيل خدمة FTP في الراوتر"}"
            )
        } finally {
            try { controlSocket?.close() } catch (_: Exception) {}
        }
    }

    private fun readFtpReply(reader: BufferedReader): FtpReply {
        val first = reader.readLine() ?: return FtpReply(0, "انتهى الاتصال")
        val code = first.take(3).toIntOrNull() ?: 0
        if (first.length >= 4 && first[3] == '-') {
            val sb = StringBuilder(first).append('\n')
            val expectedPrefix = first.take(3) + " "
            while (true) {
                val line = reader.readLine() ?: break
                sb.append(line).append('\n')
                if (line.startsWith(expectedPrefix)) break
            }
            return FtpReply(code, sb.toString().trim())
        }
        return FtpReply(code, first.trim())
    }

    private fun sendCommand(writer: BufferedWriter, reader: BufferedReader, cmd: String): FtpReply {
        writer.write(cmd)
        writer.write("\r\n")
        writer.flush()
        return readFtpReply(reader)
    }

    private fun ensureAndCwdFromRoot(
        writer: BufferedWriter,
        reader: BufferedReader,
        segments: List<String>
    ): Boolean {
        val rootRes = sendCommand(writer, reader, "CWD /")
        if (rootRes.code !in 200..299) {
            // Some FTP servers start at / by default and dislike CWD /; try CDUP twice safely
            sendCommand(writer, reader, "CDUP")
            sendCommand(writer, reader, "CDUP")
        }
        for (seg in segments) {
            val cwd = sendCommand(writer, reader, "CWD $seg")
            if (cwd.code !in 200..299) {
                sendCommand(writer, reader, "MKD $seg")
                val cwdRetry = sendCommand(writer, reader, "CWD $seg")
                if (cwdRetry.code !in 200..299) return false
            }
        }
        return true
    }

    private fun uploadSingleFile(
        writer: BufferedWriter,
        reader: BufferedReader,
        fallbackHost: String,
        remoteFileName: String,
        localFile: File
    ): Boolean {
        var dataSocket: Socket? = null
        return try {
            val dataPort = openPassivePort(writer, reader) ?: return false
            dataSocket = Socket()
            dataSocket.soTimeout = 25000
            dataSocket.connect(InetSocketAddress(fallbackHost, dataPort), 12000)

            val storReply = sendCommand(writer, reader, "STOR $remoteFileName")
            if (storReply.code !in 100..199 && storReply.code !in 200..299) {
                return false
            }

            BufferedInputStream(FileInputStream(localFile)).use { input ->
                val out = dataSocket.getOutputStream()
                val buf = ByteArray(16384)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                }
                out.flush()
            }
            dataSocket.close()
            dataSocket = null

            val completeReply = readFtpReply(reader)
            completeReply.code in 200..299
        } catch (_: Exception) {
            false
        } finally {
            try { dataSocket?.close() } catch (_: Exception) {}
        }
    }

    private fun openPassivePort(writer: BufferedWriter, reader: BufferedReader): Int? {
        val pasv = sendCommand(writer, reader, "PASV")
        if (pasv.code == 227) {
            val m = Regex("""\((\d+),(\d+),(\d+),(\d+),(\d+),(\d+)\)""").find(pasv.message)
            if (m != null) {
                val p1 = m.groupValues[5].toIntOrNull() ?: 0
                val p2 = m.groupValues[6].toIntOrNull() ?: 0
                val port = (p1 shl 8) or p2
                if (port in 1..65535) return port
            }
        }
        val epsv = sendCommand(writer, reader, "EPSV")
        if (epsv.code == 229) {
            val m = Regex("""\(\|\|\|(\d+)\|\)""").find(epsv.message)
            val port = m?.groupValues?.get(1)?.toIntOrNull()
            if (port != null && port in 1..65535) return port
        }
        return null
    }
}
