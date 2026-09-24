// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.internal.telephony;

public interface MtkCallFailCause extends com.android.internal.telephony.CallFailCause {
    int ACCESS_INFORMATION_DISCARDED = 43;
    int BEARER_NOT_AUTHORIZED = 57;
    int BEARER_NOT_IMPLEMENT = 65;
    int CALL_REJECTED = 21;
    int CHANNEL_UNACCEPTABLE = 6;
    int CM_MM_RR_CONNECTION_RELEASE = 2165;
    int CONDITIONAL_IE_ERROR = 100;
    int DESTINATION_OUT_OF_ORDER = 27;
    int FACILITY_NOT_IMPLEMENT = 69;
    int FACILITY_REJECTED = 29;
    int IE_NON_EXISTENT_OR_NOT_IMPLEMENTED = 99;
    int IMEI_NOT_ACCEPTED = 243;
    int IMS_EMERGENCY_REREG = 380;
    int INCOMING_CALL_BARRED_WITHIN_CUG = 55;
    int INCOMPATIBLE_DESTINATION = 88;
    int INTERWORKING_UNSPECIFIED = 127;
    int INVALID_MANDATORY_INFORMATION = 96;
    int INVALID_NUMBER_FORMAT = 28;
    int INVALID_TRANSACTION_ID_VALUE = 81;
    int INVALID_TRANSIT_NETWORK_SELECTION = 91;
    int MESSAGE_NOT_COMPATIBLE_WITH_PROTOCOL_STATE = 101;
    int MESSAGE_TYPE_NON_EXISTENT = 97;
    int MESSAGE_TYPE_NOT_COMPATIBLE_WITH_PROT_STATE = 98;
    int NETWORK_OUT_OF_ORDER = 38;
    int NON_SELECTED_USER_CLEARING = 26;
    int NO_ROUTE_TO_DESTINATION = 3;
    int NO_USER_RESPONDING = 18;
    int OPERATOR_DETERMINED_BARRING = 8;
    int OPTION_NOT_AVAILABLE = 79;
    int PRE_EMPTION = 25;
    int PROTOCOL_ERROR_UNSPECIFIED = 111;
    int RECOVERY_ON_TIMER_EXPIRY = 102;
    int REQUESTED_FACILITY_NOT_SUBSCRIBED = 50;
    int RESOURCE_UNAVAILABLE = 47;
    int RESTRICTED_BEARER_AVAILABLE = 70;
    int SEMANTICALLY_INCORRECT_MESSAGE = 95;
    int SERVICE_NOT_AVAILABLE = 63;
    int USER_ALERTING_NO_ANSWER = 19;
    int USER_NOT_MEMBER_OF_CUG = 87;
}
