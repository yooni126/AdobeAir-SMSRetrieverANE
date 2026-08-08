# FDPOtpANE — افزونه SMS Retriever برای Adobe AIR

یک ANE اندرویدی عمومی برای Adobe AIR / ActionScript 3 که Google Play services SMS Retriever API را در اختیار کد ActionScript قرار می‌دهد.

شناسه افزونه:

```text
com.fdp.otp
```

## قابلیت‌ها

- شروع SMS Retriever از ActionScript
- دریافت متن کامل SMS منطبق
- بدون نیاز به `READ_SMS` و `RECEIVE_SMS`
- رویدادهای `STARTED`، `MESSAGE`، `TIMEOUT`، `ERROR` و `STOPPED`
- دریافت Package Name برنامه میزبان
- محاسبه App Hash یازده‌کاراکتری برای تست و آماده‌سازی نسخه Release
- پشتیبانی از Android ARM / ARM64 / x86 / x64
- دارای پلتفرم `default` برای کامپایل سورس مشترک روی پلتفرم‌های غیراندرویدی

## محیط Build آزمایش‌شده برای v1.1.4

```text
AIR SDK: 51.3
JDK: 17
Gradle: 8.9
Android Gradle Plugin: 8.7.3
compileSdk: 34
Build Tools: 34.0.0
minSdk: 23
```

Dependency اندروید:

```gradle
com.google.android.gms:play-services-auth-api-phone:18.3.1
```

این نسخه Dependency همان نسخه‌ای است که پروژه فعلی روی آن Pin شده و به معنی «آخرین نسخه موجود» نیست.

## نصب در پروژه AIR

فایل `FDPOtpANE.ane` را از بخش Releases دریافت و به Native Extensions پروژه اضافه کنید.

Linkage را روی `External` قرار دهید.

در Application Descriptor:

```xml
<extensions>
    <extensionID>com.fdp.otp</extensionID>
</extensions>
```

مجوزهای زیر لازم نیستند:

```xml
<uses-permission android:name="android.permission.READ_SMS"/>
<uses-permission android:name="android.permission.RECEIVE_SMS"/>
```

Receiver نیز در Manifest برنامه میزبان لازم نیست؛ ANE آن را به‌صورت Dynamic ثبت می‌کند.

## ترتیب صحیح درخواست OTP

```text
کاربر درخواست کد می‌دهد
→ SMSRetrieverANE.start()
→ رویداد STARTED
→ درخواست ارسال OTP از سرور
→ دریافت SMS
→ رویداد MESSAGE
→ استخراج کد از event.message
→ ارسال کد به سرور برای Verify
```

مهم است که درخواست SMS بعد از `STARTED` ارسال شود تا Listener قبل از رسیدن پیام آماده باشد.

## نمونه کد

```actionscript
import com.fdp.otp.SMSRetrieverANE;
import com.fdp.otp.SMSRetrieverEvent;

private var smsRetriever:SMSRetrieverANE;
private var otpRequestSent:Boolean = false;

private function initOtp():void
{
    smsRetriever = SMSRetrieverANE.instance;

    if (!smsRetriever.isSupported)
    {
        trace("SMS Retriever unsupported");
        return;
    }

    smsRetriever.addEventListener(
        SMSRetrieverEvent.STARTED,
        onOtpStarted
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.MESSAGE,
        onOtpMessage
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.TIMEOUT,
        onOtpTimeout
    );

    smsRetriever.addEventListener(
        SMSRetrieverEvent.ERROR,
        onOtpError
    );
}

private function requestOtp():void
{
    otpRequestSent = false;

    if (
        smsRetriever != null &&
        smsRetriever.isSupported &&
        smsRetriever.start()
    )
    {
        return;
    }

    sendOtpRequestOnce();
}

private function onOtpStarted(
    event:SMSRetrieverEvent
):void
{
    sendOtpRequestOnce();
}

private function sendOtpRequestOnce():void
{
    if (otpRequestSent)
    {
        return;
    }

    otpRequestSent = true;

    // API اختصاصی پروژه شما
    requestOtpFromServer();
}

private function onOtpMessage(
    event:SMSRetrieverEvent
):void
{
    trace("Raw SMS:", event.message);

    var code:String = extractOtp(
        event.message,
        5
    );

    if (code == null)
    {
        return;
    }

    otpInput.text = code;
    otpInput.dispatchEventWith(
        starling.events.Event.CHANGE
    );

    // verifyOtpOnServer(code);

    cleanupOtp();
}

private function onOtpTimeout(
    event:SMSRetrieverEvent
):void
{
    trace("Timeout:", event.message);
}

private function onOtpError(
    event:SMSRetrieverEvent
):void
{
    trace("Error:", event.message);

    // ورود دستی کد همچنان قابل استفاده باشد.
    sendOtpRequestOnce();
}
```

## استخراج OTP

ANE متن کامل SMS را تحویل می‌دهد. استخراج کد باید در خود اپلیکیشن انجام شود، چون طول OTP در پروژه‌های مختلف متفاوت است.

```actionscript
private function extractOtp(
    message:String,
    digits:int
):String
{
    if (
        message == null ||
        digits < 1 ||
        digits > 12
    )
    {
        return null;
    }

    var normalized:String =
        normalizeOtpDigits(message);

    var pattern:RegExp = new RegExp(
        "(?:^|\\D)(\\d{" +
        digits +
        "})(?!\\d)"
    );

    var result:Array =
        normalized.match(pattern);

    if (
        result == null ||
        result.length < 2
    )
    {
        return null;
    }

    return String(result[1]);
}

private function normalizeOtpDigits(
    value:String
):String
{
    const persianDigits:String =
        "۰۱۲۳۴۵۶۷۸۹";

    const arabicDigits:String =
        "٠١٢٣٤٥٦٧٨٩";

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

در نتیجه این کدها همگی قابل پشتیبانی‌اند:

```text
01234
۰۱۲۳۴
٠١٢٣٤
```

## App Hash

Hash از Package Name برنامه اندروید و Certificate امضای همان نسخه ساخته می‌شود و ۱۱ کاراکتر دارد.

برای استخراج Hash در زمان توسعه:

```actionscript
var ane:SMSRetrieverANE =
    SMSRetrieverANE.instance;

trace("Package:", ane.packageName);
trace(
    "Hashes:",
    ane.getAppHashes().join(", ")
);
```

Hash نسخه Debug و Release ممکن است متفاوت باشد. Hash نسخه‌ای را روی سرور قرار دهید که واقعاً با همان Package Name و Certificate بین کاربران توزیع می‌شود.

`getAppHashes()` را ابزار Development در نظر بگیرید. سرور نباید Hash مورد اعتماد خود را به‌صورت Dynamic از Client دریافت کند.

## قالب SMS

SMS باید شامل OTP و App Hash یازده‌کاراکتری باشد و کل پیام حداکثر ۱۴۰ بایت باشد.

```text
کد ورود شما: 01234
AbCdEfGh123
```

Hash بالا فقط نمونه است.

OTP را سمت سرور تولید و سمت سرور Verify کنید و کد OTP را در Response درخواست ارسال پیامک به Client برنگردانید.

## API

```actionscript
SMSRetrieverANE.instance
SMSRetrieverANE.instance.isSupported
SMSRetrieverANE.instance.start()
SMSRetrieverANE.instance.stop()
SMSRetrieverANE.instance.packageName
SMSRetrieverANE.instance.getAppHashes()
SMSRetrieverANE.instance.dispose()
```

رویدادها:

```actionscript
SMSRetrieverEvent.STARTED
SMSRetrieverEvent.MESSAGE
SMSRetrieverEvent.TIMEOUT
SMSRetrieverEvent.ERROR
SMSRetrieverEvent.STOPPED
```

مقدار `event.message` در رویداد `MESSAGE` متن کامل SMS است.

## نکته Singleton

`SMSRetrieverANE.instance` یک Singleton است. اگر چند Screen از ANE استفاده می‌کنند، هنگام خروج از هر Screen Listenerهای همان Screen را حذف و `stop()` را اجرا کنید.

معمولاً `dispose()` را در هر Screen صدا نزنید؛ فقط زمانی آن را اجرا کنید که واقعاً می‌خواهید ExtensionContext به‌طور کامل Destroy شود.

## Build از سورس

PowerShell:

```powershell
$env:AIRSDK = "C:\SDKs\AIRSDK"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:ANDROID_SDK_ROOT = "C:\Android\Sdk"
$env:ANDROID_HOME = $env:ANDROID_SDK_ROOT
$env:OTP_COMPILE_SDK = "34"
```

اگر Gradle Wrapper داخل Repository نیست:

```bat
create_gradle_wrapper.bat
```

سپس:

```bat
build.bat
```

خروجی:

```text
build\FDPOtpANE.ane
```

برای Repository عمومی بهتر است فایل‌های استاندارد Gradle Wrapper نیز Commit شوند:

```text
gradlew
gradlew.bat
gradle/wrapper/gradle-wrapper.jar
gradle/wrapper/gradle-wrapper.properties
```

## License

در این بسته License به‌صورت قطعی انتخاب نشده است. قبل از پابلیک‌کردن Repository یک License مشخص کنید.

برای انتشار Open Source با محدودیت کم، MIT گزینه رایجی است. فایل `LICENSE.template` قرار داده شده؛ نام صاحب Copyright را اصلاح کنید و فایل را به `LICENSE` تغییر نام دهید.

## مستندات رسمی

- Google SMS Retriever API: https://developer.android.com/identity/sms-retriever
- Google SMS verification / App Hash: https://developers.google.com/identity/sms-retriever/verify
- AIR Native Extensions: https://airsdk.dev/docs/building/using-native-extensions
