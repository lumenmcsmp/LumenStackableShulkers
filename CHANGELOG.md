# Changelog

## 0.1.1
- Network channel ids now end in `_v2`. Clients on an older jar no longer share a channel with the server, so the mod stays inactive for them instead of causing a decode error. Client and server must both be 0.1.1.

## 0.1.0+26.3
- First release: empty shulker boxes stack to 1, 16 (default) or 64. `/stackableshulkers get|set`, server config synced to clients.
