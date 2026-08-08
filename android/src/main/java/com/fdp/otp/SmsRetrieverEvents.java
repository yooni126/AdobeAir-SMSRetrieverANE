package com.fdp.otp;

final class SmsRetrieverEvents {
    static final String STARTED = "SMS_RETRIEVER_STARTED";
    static final String MESSAGE = "SMS_RETRIEVER_MESSAGE";
    static final String TIMEOUT = "SMS_RETRIEVER_TIMEOUT";
    static final String ERROR = "SMS_RETRIEVER_ERROR";
    static final String STOPPED = "SMS_RETRIEVER_STOPPED";

    private SmsRetrieverEvents() {
    }
}
