package com.fdp.otp
{
    import flash.events.Event;

    public final class SMSRetrieverEvent extends Event
    {
        public static const STARTED:String = "smsRetrieverStarted";
        public static const MESSAGE:String = "smsRetrieverMessage";
        public static const TIMEOUT:String = "smsRetrieverTimeout";
        public static const ERROR:String = "smsRetrieverError";
        public static const STOPPED:String = "smsRetrieverStopped";

        public var message:String;

        public function SMSRetrieverEvent(
            type:String,
            message:String = "",
            bubbles:Boolean = false,
            cancelable:Boolean = false
        )
        {
            super(type, bubbles, cancelable);
            this.message = message;
        }

        override public function clone():Event
        {
            return new SMSRetrieverEvent(
                type,
                message,
                bubbles,
                cancelable
            );
        }
    }
}
