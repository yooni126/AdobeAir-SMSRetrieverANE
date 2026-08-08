package com.fdp.otp;

import com.adobe.fre.FREContext;
import com.adobe.fre.FREExtension;

public final class SmsRetrieverExtension implements FREExtension {
    @Override
    public void initialize() {
        // No global initialization is required.
    }

    @Override
    public FREContext createContext(String contextType) {
        return new SmsRetrieverExtensionContext();
    }

    @Override
    public void dispose() {
        // Context cleanup is performed in SmsRetrieverExtensionContext.dispose().
    }
}
