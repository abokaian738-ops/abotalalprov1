# ================================================================
# ALAMER V10 - HotSpot speed selection + Play Store update control
# RouterOS 6.49.x / 7.x
# Run from Terminal after taking a backup.
# Does NOT change user records, passwords, User Manager packages,
# existing firewall rules, or existing profile scripts.
# ================================================================

# 1) Add the two Google Play update hostnames to a dedicated list.
:if ([:len [/ip firewall address-list find where list="ALAMER-PLAY-DOMAINS" and address="play-fe.googleapis.com"]] = 0) do={
    /ip firewall address-list add list=ALAMER-PLAY-DOMAINS address=play-fe.googleapis.com comment="ALAMER V10 - Google Play updates"
}
:if ([:len [/ip firewall address-list find where list="ALAMER-PLAY-DOMAINS" and address="play-lh.googleusercontent.com"]] = 0) do={
    /ip firewall address-list add list=ALAMER-PLAY-DOMAINS address=play-lh.googleusercontent.com comment="ALAMER V10 - Google Play updates CDN"
}

# 2) Add one narrowly scoped filter rule. It only affects client IPs
# placed in ALAMER-PLAY-BLOCK by the HotSpot profile script.
:if ([:len [/ip firewall filter find where comment="ALAMER V10 - block Play update endpoints"]] = 0) do={
    /ip firewall filter add chain=forward action=drop src-address-list=ALAMER-PLAY-BLOCK dst-address-list=ALAMER-PLAY-DOMAINS comment="ALAMER V10 - block Play update endpoints" place-before=0
}

# 3) Create a disabled SPEED anchor. Per-client queues are inserted before it.
:if ([:len [/queue simple find where name="SPEED"]] = 0) do={
    /queue simple add name=SPEED target=0.0.0.0/32 max-limit=0/0 disabled=yes comment="ALAMER V10 anchor - keep near top"
}

# 4) HotSpot profile hook.
# login.html sends the selected metadata in the hidden domain field as speed|play-state.
# HotSpot Active exposes domain for the RADIUS/User Manager session.
:local alamerOnLogin ":local ip \$address;\r\n:local target (\$ip . \"/32\");\r\n:local activeId [/ip hotspot active find where user=\$user and address=\$ip];\r\n:local meta \"\";\r\n:if ([:len \$activeId] > 0) do={:set meta [/ip hotspot active get \$activeId domain];};\r\n:if (\$meta = \"\") do={:log warning \"ALAMER V10: no RADIUS domain metadata; the HotSpot profile rate remains in effect.\";};\r\n:local sep [:find \$meta \"|\"];\r\n:local speed \"default\";\r\n:local play \"on\";\r\n:if (\$sep != nil) do={:set speed [:pick \$meta 0 \$sep]; :set play [:pick \$meta (\$sep + 1) [:len \$meta]];};\r\n:local up \"\";\r\n:local down \"\";\r\n:if (\$speed=\"1M\") do={:set up \"512k\"; :set down \"1M\";};\r\n:if (\$speed=\"2M\") do={:set up \"1M\"; :set down \"2M\";};\r\n:if (\$speed=\"4M\") do={:set up \"2M\"; :set down \"4M\";};\r\n:if (\$speed=\"8M\") do={:set up \"2M\"; :set down \"8M\";};\r\n:if (\$speed=\"gaming\") do={:set up \"5M\"; :set down \"10M\";};\r\n:local oldQueue [/queue simple find where comment=\"ALAMER-V10\" and target=\$target];\r\n:if ([:len \$oldQueue] > 0) do={/queue simple remove \$oldQueue;};\r\n:if (\$speed != \"default\" && \$down != \"\") do={/queue simple add name=(\"ALAMER-\" . \$ip) target=\$target max-limit=(\$up . \"/\" . \$down) comment=\"ALAMER-V10\" place-before=[find where name=\"SPEED\"];};\r\n:local oldBlock [/ip firewall address-list find where list=\"ALAMER-PLAY-BLOCK\" and address=\$ip];\r\n:if ([:len \$oldBlock] > 0) do={/ip firewall address-list remove \$oldBlock;};\r\n:if (\$play=\"off\") do={/ip firewall address-list add list=ALAMER-PLAY-BLOCK address=\$ip comment=\"ALAMER V10 Play updates disabled\";};"

:local alamerOnLogout ":local ip \$address;\r\n:local target (\$ip . \"/32\");\r\n:local oldQueue [/queue simple find where comment=\"ALAMER-V10\" and target=\$target];\r\n:if ([:len \$oldQueue] > 0) do={/queue simple remove \$oldQueue;};\r\n:local oldBlock [/ip firewall address-list find where list=\"ALAMER-PLAY-BLOCK\" and address=\$ip];\r\n:if ([:len \$oldBlock] > 0) do={/ip firewall address-list remove \$oldBlock;};"

# Create/update the dedicated profile without touching other profiles.
:if ([:len [/ip hotspot user profile find where name="ALAMER-V10"]] = 0) do={
    /ip hotspot user profile add name=ALAMER-V10 on-login=$alamerOnLogin on-logout=$alamerOnLogout comment="ALAMER V10 integration"
} else={
    /ip hotspot user profile set [find where name="ALAMER-V10"] on-login=$alamerOnLogin on-logout=$alamerOnLogout comment="ALAMER V10 integration"
}

# 5) Enable split-user-domain on HotSpot server profiles so the metadata
# suffix can be separated from username for RADIUS/User Manager sessions.
/ip hotspot profile set [find] split-user-domain=yes

# 6) Report FastTrack status. We do NOT disable or rewrite existing FastTrack
# rules automatically because that could affect the whole network.
:if ([:len [/ip firewall filter find where action=fasttrack-connection and disabled=no]] > 0) do={
    :log warning "ALAMER V10: FastTrack is enabled. Simple queues may not shape FastTracked traffic; review FastTrack exclusions for HotSpot clients."
} else={
    :log info "ALAMER V10: no enabled FastTrack rule detected."
}

:log info "ALAMER V10 installation complete. Copy on-login and on-logout from profile ALAMER-V10 to the HotSpot user profiles used by local HotSpot and User Manager/RADIUS cards."
