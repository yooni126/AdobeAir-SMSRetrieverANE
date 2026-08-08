# FDPOtpANE — SMS Retriever ANE for Adobe AIR

A lightweight Android Native Extension (ANE) for Adobe AIR / ActionScript 3 that wraps Google Play services **SMS Retriever API**.

It lets an AIR application receive the full text of a matching verification SMS without requesting `READ_SMS` or `RECEIVE_SMS` permissions. Your ActionScript code can then extract the OTP and submit it to your server.

> Extension ID: `com.fdp.otp`

## Features

- Start Google SMS Retriever from ActionScript 3
- Receive the full matching SMS text
- No `READ_SMS` or `RECEIVE_SMS` runtime permissions
- `STARTED`, `MESSAGE`, `TIMEOUT`, `ERROR`, and `STOPPED` events
- Read the host Android package name
- Compute the 11-character app hash for development/testing
- Supports Android ARM, ARM64, x86, and x64 ANE platforms
- Includes a `default` platform so shared ActionScript code can still compile/package for non-Android targets
- Dynamically registers the Android receiver; no receiver entry is required in the host app manifest

## Tested build environment

Version `1.1.4` was built with:

- AIR SDK 51.3
- JDK 17
- Gradle 8.9
- Android Gradle Plugin 8.7.3
- Android `compileSdk 34`
- Android Build Tools `34.0.0`
- Android `minSdk 23`
- Google Play services dependency:

```gradle
com.google.android.gms:play-services-auth-api-phone:18.3.1
```

The dependency version above is the version pinned by this repository; it is not a claim that it is the newest available version.

## Installation

### 1. Add the ANE

Download `FDPOtpANE.ane` from the GitHub Releases page and add it to your Adobe AIR project's Native Extensions.

When using Flash Builder, use **External** linkage for the ANE. With command-line compilation, include it through `-external-library-path`, and package the app with the directory containing the ANE through `-extdir`.

### 2. Add the extension ID

Add the following entry inside the `<extensions>` section of your AIR application descriptor:

```xml
<extensions>
    <extensionID>com.fdp.otp</extensionID>
</extensions>
```

### 3. Do not add SMS permissions

The following permissions are **not required**:

```xml
<!-- Do not add these for SMS Retriever -->
<uses-permission android:name="android.permission.READ_SMS"/>
<uses-permission android:name="android.permission.RECEIVE_SMS"/>
```

No SMS Retriever receiver needs to be added to the host application's manifest. The ANE registers it dynamically.

## Recommended verification flow

Start SMS Retriever **before** asking your server to send the OTP.

Recommended order:

```text
User requests OTP
      ↓
SMSRetrieverANE.start()
      ↓
SMSRetrieverEvent.STARTED
      ↓
Request OTP from your HTTPS API
      ↓
Server sends SMS
      ↓
SMSRetrieverEvent.MESSAGE
      ↓
Extract OTP from event.message
      ↓
Send OTP back to your server for verification
```

Waiting for `STARTED` before asking the server to send the message reduces the chance of the SMS arriving before the listener is ready.

## Basic ActionScript 3 usage

```actionscript
import com.fdp.otp.SMSRetrieverANE;
import com.fdp.otp.SMSRetrieverEvent;

private var smsRetriever:SMSRetrieverANE;
private var otpRequestSent:Boolean = false;

private function initializeSmsRetriever():void
{
    smsRetriever = SMSRetrieverANE.instance;

    if (!smsRetriever.isSupported)
    {
        trace("[OTP] SMS Retriever is unavailable on this platform.");
        return;
    }

    smsRetriever.addEventListener(
        SMSRetrieverEvent.STARTED,
        smsRetrieverStartedHandler
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.MESSAGE,
        smsRetrieverMessageHandler
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.TIMEOUT,
        smsRetrieverTimeoutHandler
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.ERROR,
        smsRetrieverErrorHandler
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.STOPPED,
        smsRetrieverStoppedHandler
    );
}

private function requestOtp():void
{
    otpRequestSent = false;

    if (smsRetriever != null && smsRetriever.isSupported)
    {
        var accepted:Boolean = smsRetriever.start();

        trace("[OTP] start() accepted:", accepted);

        if (accepted)
        {
            // Wait for SMSRetrieverEvent.STARTED.
            return;
        }
    }

    // Fallback: the user can still enter the SMS code manually.
    sendOtpRequestOnce();
}

private function smsRetrieverStartedHandler(
    event:SMSRetrieverEvent
):void
{
    trace("[OTP] Retriever started:", event.message);
    sendOtpRequestOnce();
}

private function sendOtpRequestOnce():void
{
    if (otpRequestSent)
    {
        return;
    }

    otpRequestSent = true;

    // Replace this with your own HTTPS API call.
    requestOtpFromServer();
}

private function requestOtpFromServer():void
{
    // Example:
    // api.requestOtp(phoneNumber);
}

private function smsRetrieverMessageHandler(
    event:SMSRetrieverEvent
):void
{
    trace("[OTP] Raw SMS:", event.message);

    var code:String = extractOtp(event.message, 5);

    if (code == null)
    {
        trace("[OTP] Expected OTP was not found.");
        return;
    }

    otpInput.text = code;

    // Optional for Feathers/Starling logic listening to CHANGE.
    otpInput.dispatchEventWith(starling.events.Event.CHANGE);

    // Recommended: verify the code with your server here.
    // verifyOtpOnServer(code);

    cleanupSmsRetriever();
}

private function smsRetrieverTimeoutHandler(
    event:SMSRetrieverEvent
):void
{
    trace("[OTP] Timeout:", event.message);

    // Keep manual OTP entry available.
}

private function smsRetrieverErrorHandler(
    event:SMSRetrieverEvent
):void
{
    trace("[OTP] Error:", event.message);

    // Keep the login flow usable even if Retriever cannot start.
    sendOtpRequestOnce();
}

private function smsRetrieverStoppedHandler(
    event:SMSRetrieverEvent
):void
{
    trace("[OTP] Stopped:", event.message);
}

private function cleanupSmsRetriever():void
{
    if (smsRetriever == null)
    {
        return;
    }

    smsRetriever.stop();

    smsRetriever.removeEventListener(
        SMSRetrieverEvent.STARTED,
        smsRetrieverStartedHandler
    );

    smsRetriever.removeEventListener(
        SMSRetrieverEvent.MESSAGE,
        smsRetrieverMessageHandler
    );

    smsRetriever.removeEventListener(
        SMSRetrieverEvent.TIMEOUT,
        smsRetrieverTimeoutHandler
    );

    smsRetriever.removeEventListener(
        SMSRetrieverEvent.ERROR,
        smsRetrieverErrorHandler
    );

    smsRetriever.removeEventListener(
        SMSRetrieverEvent.STOPPED,
        smsRetrieverStoppedHandler
    );
}
```

### OTP extraction helper

The ANE intentionally returns the **full SMS body**. OTP parsing belongs to the host app because OTP length and message format vary between projects.

This helper extracts an exact-length numeric OTP and preserves leading zeroes:

```actionscript
private function extractOtp(message:String, digits:int):String
{
    if (message == null || digits < 1 || digits > 12)
    {
        return null;
    }

    var normalized:String = normalizeOtpDigits(message);

    var pattern:RegExp = new RegExp(
        "(?:^|\\D)(\\d{" + digits + "})(?!\\d)"
    );

    var result:Array = normalized.match(pattern);

    if (result == null || result.length < 2)
    {
        return null;
    }

    return String(result[1]);
}

private function normalizeOtpDigits(value:String):String
{
    const persianDigits:String = "۰۱۲۳۴۵۶۷۸۹";
    const arabicDigits:String = "٠١٢٣٤٥٦٧٨٩";

    for (var i:int = 0; i < 10; i++)
    {
        value = value
            .split(persianDigits.charAt(i))
            .join(String(i));

        value = value
            .split(arabicDigits.charAt(i))
            .join(String(i));
    }

    return value;
}
```

Examples:

```text
Code: 01234
کد تایید: ۰۱۲۳۴
OTP: ٠١٢٣٤
```

All three can be normalized to:

```text
01234
```

## App hash

Google SMS Retriever routes the matching SMS to your application using an **11-character app hash** derived from the Android package name and the app signing certificate.

During development, the ANE can print the package and calculated hash values:

```actionscript
var ane:SMSRetrieverANE = SMSRetrieverANE.instance;

trace("Package:", ane.packageName);
trace("Hashes:", ane.getAppHashes().join(", "));
```

Use the hash from the actual signed build that users will install. Debug and release builds can produce different hashes when they use different signing certificates.

`getAppHashes()` is intended as a development helper. Do **not** design your backend to accept a hash dynamically supplied by the client. Store the expected production hash on the server/configuration side.

## SMS format

The verification SMS must contain:

- a one-time code
- the 11-character app hash
- no more than 140 bytes total

Example:

```text
Your ExampleApp code is: 01234
AbCdEfGh123
```

The hash above is only an example. Replace it with the hash for your own signed application.

The server should generate and verify OTPs server-side. Do not return the OTP to the application in the response to the "send OTP" request.

## API reference

### `SMSRetrieverANE.instance`

Returns the singleton ANE instance.

### `isSupported:Boolean`

`true` when the Android native extension context is available. It is `false` on the `default` platform.

### `start():Boolean`

Registers the SMS receiver and requests Google Play services to start SMS Retriever.

A return value of `true` means the start request was accepted by the ANE. Wait for `SMSRetrieverEvent.STARTED` before asking your server to send the OTP.

### `stop():void`

Stops listening and unregisters the receiver. Dispatches `SMSRetrieverEvent.STOPPED`.

### `packageName:String`

Returns the Android package name of the host application.

### `getAppHashes():Array`

Returns the calculated SMS Retriever app hash values for the currently installed/signed host application.

Use this for development and release preparation, not as a dynamic trust mechanism.

### `dispose():void`

Disposes the native `ExtensionContext` and resets the singleton.

For applications with multiple screens using the same singleton, normally remove your screen's event listeners and call `stop()` when leaving the screen. Do not call `dispose()` from every screen unless you intentionally want to destroy the extension context.

## Events

| Event | Constant | `message` value |
|---|---|---|
| Started | `SMSRetrieverEvent.STARTED` | Status text |
| Message received | `SMSRetrieverEvent.MESSAGE` | Full SMS body |
| Timeout | `SMSRetrieverEvent.TIMEOUT` | Timeout status text |
| Error | `SMSRetrieverEvent.ERROR` | Error details |
| Stopped | `SMSRetrieverEvent.STOPPED` | Stop status text |

Google SMS Retriever listens for one matching message for up to about five minutes. The host application may use a shorter UI timeout if desired.

## Non-Android targets

The ANE includes a `default` platform containing the ActionScript library but no Android native implementation.

This allows shared ActionScript source to reference `com.fdp.otp` while packaging for another platform, provided the ANE is also available to that build. On those platforms:

```actionscript
SMSRetrieverANE.instance.isSupported == false
```

Your application should then continue with normal/manual OTP entry or the platform's own OTP autofill mechanism.

## Build from source

### Environment variables

PowerShell example:

```powershell
$env:AIRSDK = "C:\SDKs\AIRSDK"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:ANDROID_SDK_ROOT = "C:\Android\Sdk"
$env:ANDROID_HOME = $env:ANDROID_SDK_ROOT
$env:OTP_COMPILE_SDK = "34"
```

CMD example:

```bat
set AIRSDK=C:\SDKs\AIRSDK
set JAVA_HOME=C:\Program Files\Java\jdk-17
set ANDROID_SDK_ROOT=C:\Android\Sdk
set ANDROID_HOME=%ANDROID_SDK_ROOT%
set OTP_COMPILE_SDK=34
```

### Gradle Wrapper

If `gradlew` / `gradlew.bat` and `gradle/wrapper` are not already present, run:

```bat
create_gradle_wrapper.bat
```

That bootstrap script generates a Gradle 8.9 wrapper in an isolated temporary project.

For a public repository, committing the standard Gradle Wrapper files is recommended so contributors do not need a globally installed Gradle just to build the project.

### Build

```bat
build.bat
```

Output:

```text
build\FDPOtpANE.ane
```

The build performs these steps:

```text
Android AAR
   ↓
classes.jar
   ↓
ActionScript SWC
   ↓
library.swf
   ↓
ADT ANE packaging
   ↓
build\FDPOtpANE.ane
```

The first online Gradle build must be able to resolve the Google Maven dependency. Later builds can use Gradle's local cache when the required artifacts are already available.

## Project structure

```text
android/
  src/main/java/com/fdp/otp/
    AppSignatureHelper.java
    SmsRetrieverEvents.java
    SmsRetrieverExtension.java
    SmsRetrieverExtensionContext.java

as3/
  src/com/fdp/otp/
    SMSRetrieverANE.as
    SMSRetrieverEvent.as

extension.xml
platform.xml
build.gradle
settings.gradle
build.bat
create_gradle_wrapper.bat
```

## Security notes

- Treat the app hash as a routing identifier, not as a secret or authentication credential.
- Generate OTPs on the server.
- Verify OTPs on the server.
- Expire OTPs and prevent reuse.
- Do not return OTP values in the response to the OTP-request endpoint.
- Keep manual code entry available as a fallback when SMS Retriever is unavailable or times out.

## Troubleshooting

### `SMS Retriever is unavailable`

Check `SMSRetrieverANE.instance.isSupported`. Native functionality is Android-only; the `default` platform intentionally returns unsupported.

### `STARTED` never arrives

Inspect `SMSRetrieverEvent.ERROR`. Also confirm that Google Play services are present and working on the device.

### SMS arrives but `MESSAGE` never fires

Check that:

1. the SMS contains the correct 11-character hash for the installed/signing certificate,
2. the message is within the SMS Retriever message size requirement,
3. Retriever was started before the server sent the SMS,
4. you are testing the hash for the same package name and signing certificate as the installed app.

### Debug hash works but release hash does not

Debug and release builds can use different signing certificates. Extract the hash from the signed release build that will actually be distributed.

### Gradle cannot resolve Google dependencies

The project needs access to Google's Maven repository for the pinned `play-services-auth-api-phone` dependency. Fix the machine/network Gradle configuration, then perform at least one online build so the dependency can be cached locally.

## Version

Current extension version:

```text
1.1.4
```

## License

A license is intentionally not asserted in this generated repository package. Before publishing for public reuse, choose a license and add a `LICENSE` file.

For a permissive open-source release, the MIT License is a common option. A `LICENSE.template` file is included; replace the placeholder copyright holder before renaming it to `LICENSE`.

## References

- Google SMS Retriever API: https://developer.android.com/identity/sms-retriever
- Google server-side SMS verification and app hash format: https://developers.google.com/identity/sms-retriever/verify
- AIR SDK — Using native extensions: https://airsdk.dev/docs/building/using-native-extensions

