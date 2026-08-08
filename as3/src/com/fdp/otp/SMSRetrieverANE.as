package com.fdp.otp
{
    import flash.events.EventDispatcher;
    import flash.events.StatusEvent;
    import flash.external.ExtensionContext;
    import flash.system.Capabilities;

    public final class SMSRetrieverANE extends EventDispatcher
    {
        public static const EXTENSION_ID:String =
            "com.fdp.otp";

        private static const NATIVE_STARTED:String =
            "SMS_RETRIEVER_STARTED";
        private static const NATIVE_MESSAGE:String =
            "SMS_RETRIEVER_MESSAGE";
        private static const NATIVE_TIMEOUT:String =
            "SMS_RETRIEVER_TIMEOUT";
        private static const NATIVE_ERROR:String =
            "SMS_RETRIEVER_ERROR";
        private static const NATIVE_STOPPED:String =
            "SMS_RETRIEVER_STOPPED";

        private static var _instance:SMSRetrieverANE;
        private var _context:ExtensionContext;

        public function SMSRetrieverANE(enforcer:SingletonEnforcer)
        {
            super();

            if (enforcer == null)
            {
                throw new Error("Use SMSRetrieverANE.instance.");
            }

            if (!isAndroidPlatform())
            {
                return;
            }

            try
            {
                _context = ExtensionContext.createExtensionContext(
                    EXTENSION_ID,
                    null
                );
            }
            catch (error:Error)
            {
                trace("[SMS Retriever ANE] Context error:", error.message);
            }

            if (_context != null)
            {
                _context.addEventListener(
                    StatusEvent.STATUS,
                    nativeStatusHandler
                );
            }
        }

        public static function get instance():SMSRetrieverANE
        {
            if (_instance == null)
            {
                _instance = new SMSRetrieverANE(
                    new SingletonEnforcer()
                );
            }
            return _instance;
        }

        public function get isSupported():Boolean
        {
            return _context != null && isAndroidPlatform();
        }

        public function start():Boolean
        {
            if (_context == null)
            {
                return false;
            }
            return Boolean(_context.call("start"));
        }

        public function stop():void
        {
            if (_context != null)
            {
                _context.call("stop");
            }
        }

        public function get packageName():String
        {
            if (_context == null)
            {
                return "";
            }
            return String(_context.call("getPackageName"));
        }

        public function getAppHashes():Array
        {
            if (_context == null)
            {
                return [];
            }

            var value:String = String(
                _context.call("getAppHashes")
            );

            if (value == null || value.length == 0)
            {
                return [];
            }

            return value.split(",");
        }

        public function dispose():void
        {
            if (_context == null)
            {
                return;
            }

            _context.removeEventListener(
                StatusEvent.STATUS,
                nativeStatusHandler
            );
            _context.dispose();
            _context = null;
            _instance = null;
        }

        private static function isAndroidPlatform():Boolean
        {
            return Capabilities.version.indexOf("AND") == 0;
        }

        private function nativeStatusHandler(event:StatusEvent):void
        {
            var eventType:String;

            switch (event.code)
            {
                case NATIVE_STARTED:
                    eventType = SMSRetrieverEvent.STARTED;
                    break;

                case NATIVE_MESSAGE:
                    eventType = SMSRetrieverEvent.MESSAGE;
                    break;

                case NATIVE_TIMEOUT:
                    eventType = SMSRetrieverEvent.TIMEOUT;
                    break;

                case NATIVE_ERROR:
                    eventType = SMSRetrieverEvent.ERROR;
                    break;

                case NATIVE_STOPPED:
                    eventType = SMSRetrieverEvent.STOPPED;
                    break;

                default:
                    return;
            }

            dispatchEvent(
                new SMSRetrieverEvent(eventType, event.level)
            );
        }
    }
}

internal final class SingletonEnforcer
{
}
