/*
 * Copyright (c) 2016 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

#pragma once

#include <cstdlib>
#include <memory>

#include <hardware/ril/librilutils/proto/sap-api.pb.h>
#include <pb_decode.h>

namespace sap {

// Decoded APDU and ATR byte arrays belong to nanopb. Keep them alive until
// the HIDL callback returns, including when its vector borrows those bytes.
struct ReleaseResponse {
    const pb_field_t* fields = nullptr;

    void operator()(void* data) const {
        pb_release(fields, data);
        std::free(data);
    }
};

using Response = std::unique_ptr<void, ReleaseResponse>;

template <typename T>
Response decode(pb_istream_t& stream, const pb_field_t* fields) {
    void* data = std::calloc(1, sizeof(T));
    if (!data) return {};
    if (!pb_decode(&stream, fields, data)) {
        // pb_decode releases its pointer fields on failure.
        std::free(data);
        return {};
    }
    return Response(data, ReleaseResponse{fields});
}

inline Response decodeResponse(const MsgHeader& message, MsgType type) {
    if (!message.payload) return {};
    auto stream = pb_istream_from_buffer(message.payload->bytes, message.payload->size);
    switch (message.id) {
        case MsgId_RIL_SIM_SAP_CONNECT:
            return decode<RIL_SIM_SAP_CONNECT_RSP>(stream, RIL_SIM_SAP_CONNECT_RSP_fields);
        case MsgId_RIL_SIM_SAP_DISCONNECT:
            if (type == MsgType_RESPONSE) {
                return decode<RIL_SIM_SAP_DISCONNECT_RSP>(stream, RIL_SIM_SAP_DISCONNECT_RSP_fields);
            }
            return decode<RIL_SIM_SAP_DISCONNECT_IND>(stream, RIL_SIM_SAP_DISCONNECT_IND_fields);
        case MsgId_RIL_SIM_SAP_APDU:
            return decode<RIL_SIM_SAP_APDU_RSP>(stream, RIL_SIM_SAP_APDU_RSP_fields);
        case MsgId_RIL_SIM_SAP_TRANSFER_ATR:
            return decode<RIL_SIM_SAP_TRANSFER_ATR_RSP>(stream, RIL_SIM_SAP_TRANSFER_ATR_RSP_fields);
        case MsgId_RIL_SIM_SAP_POWER:
            return decode<RIL_SIM_SAP_POWER_RSP>(stream, RIL_SIM_SAP_POWER_RSP_fields);
        case MsgId_RIL_SIM_SAP_RESET_SIM:
            return decode<RIL_SIM_SAP_RESET_SIM_RSP>(stream, RIL_SIM_SAP_RESET_SIM_RSP_fields);
        case MsgId_RIL_SIM_SAP_STATUS:
            return decode<RIL_SIM_SAP_STATUS_IND>(stream, RIL_SIM_SAP_STATUS_IND_fields);
        case MsgId_RIL_SIM_SAP_TRANSFER_CARD_READER_STATUS:
            return decode<RIL_SIM_SAP_TRANSFER_CARD_READER_STATUS_RSP>(stream, RIL_SIM_SAP_TRANSFER_CARD_READER_STATUS_RSP_fields);
        case MsgId_RIL_SIM_SAP_ERROR_RESP:
            return decode<RIL_SIM_SAP_ERROR_RSP>(stream, RIL_SIM_SAP_ERROR_RSP_fields);
        case MsgId_RIL_SIM_SAP_SET_TRANSFER_PROTOCOL:
            return decode<RIL_SIM_SAP_SET_TRANSFER_PROTOCOL_RSP>(stream, RIL_SIM_SAP_SET_TRANSFER_PROTOCOL_RSP_fields);
        default:
            return {};
    }
}

}  // namespace sap
