package jp.local.call050;

import android.net.Uri;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.telecom.PhoneAccount;

public final class ScreeningService extends CallScreeningService {
    @Override
    public void onScreenCall(Call.Details call) {
        if (call.getCallDirection() != Call.Details.DIRECTION_INCOMING) {
            return;
        }

        CallResponse.Builder response = new CallResponse.Builder();
        Uri handle = call.getHandle();
        if (handle != null && PhoneAccount.SCHEME_TEL.equals(handle.getScheme())) {
            String number = handle.getSchemeSpecificPart();
            Mode mode = Mode.OFF;
            if (NumberRule.matches(number)) {
                mode = Mode.load(this);
            } else if (NumberRule.matchesInternational(number, InternationalPrefixes.load(this))) {
                mode = Mode.REJECT;
            }
            if (mode == Mode.REJECT) {
                response.setDisallowCall(true).setRejectCall(true).setSkipNotification(true);
            } else if (mode == Mode.SILENCE) {
                response.setSilenceCall(true);
            }
        }
        respondToCall(call, response.build());
    }
}
