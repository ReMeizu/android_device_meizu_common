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

#ifdef __cplusplus
#include <android/hardware/radio/1.0/ISap.h>
namespace sap {
using Interface = android::hardware::radio::V1_0::ISap;
}
#endif

#include <libril/ril_ex.h>

// Both sides of the rild/libril boundary must agree on the vendor SAP callback.
typedef RIL_RadioFunctions SapRadioFunctions;
typedef SapRadioFunctions *(*SapInit)(const struct RIL_Env *, int, char **);

#ifdef __cplusplus
extern "C" {
#endif

void RIL_register_socket(SapInit init, RIL_SOCKET_TYPE type, int argc, char **argv);

#ifdef __cplusplus
}
#endif
