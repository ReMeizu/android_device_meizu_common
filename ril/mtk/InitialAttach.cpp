/*
 * Copyright 2017, The Android Open Source Project
 * Based on the MediaTek Oreo radio port by daniel_hk.
 * SPDX-License-Identifier: Apache-2.0
 */

#include <cutils/properties.h>
#include <cstdio>
#include <cstring>

struct RILChannelCtx;
extern "C" void getIaCache(char* cache);

// The vendor cache uses the first SIM property only for passwordless APNs.
// Compare in memory without printing subscriber identifiers or credentials.
extern "C" int isInitialAttachAPN(const char* apn, const char* protocol, int authType,
                                  const char* username, const char* password, RILChannelCtx*) {
    char cache[PROPERTY_VALUE_MAX * 2] = {};
    getIaCache(cache);
    cache[sizeof(cache) - 1] = 0;
    if (!cache[0] || !apn) return 0;
    if (std::strcmp(apn, "ctnet") == 0) return 1;
    if (!protocol) return 0;

    char iccid[PROPERTY_VALUE_MAX] = {};
    if (!password || !password[0]) {
        property_get("ril.iccid.sim1", iccid, "");
    }

    char expected[sizeof(cache)];
    int len = std::snprintf(expected, sizeof(expected), "%s,%s,%d,%s,0,%s",
                            iccid, protocol, authType, username ? username : "", apn);
    return len >= 0 && static_cast<size_t>(len) < sizeof(expected) &&
           std::strcmp(expected, cache) == 0;
}
