# FDPOtpANE v1.1.4

First public-ready release of the Adobe AIR Android SMS Retriever ANE.

## Highlights

- Extension ID: `com.fdp.otp`
- Google SMS Retriever API bridge for ActionScript 3
- No `READ_SMS` or `RECEIVE_SMS` permissions required
- Full SMS body delivered through `SMSRetrieverEvent.MESSAGE`
- `STARTED`, `MESSAGE`, `TIMEOUT`, `ERROR`, and `STOPPED` events
- Host package-name helper
- 11-character app-hash development helper
- Android ARM / ARM64 / x86 / x64 ANE platforms
- `default` platform for shared non-Android ActionScript builds
- Android 13+ dynamic receiver registration support
- Runtime Gradle dependency on `play-services-auth-api-phone:18.3.1`

## Asset

Attach the compiled file below to this GitHub Release:

```text
FDPOtpANE.ane
```

See `README.md` for installation, SMS format, app hash, ActionScript usage, build instructions, and security notes.
