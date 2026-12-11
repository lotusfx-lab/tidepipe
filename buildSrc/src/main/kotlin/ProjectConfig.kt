/*
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

const val NEWPIPE_VERSION_SDK_COMPILE_MAJOR = 37
const val NEWPIPE_VERSION_SDK_COMPILE_MINOR = 0
const val NEWPIPE_VERSION_SDK_MIN = 23
const val NEWPIPE_VERSION_SDK_TARGET = 35

const val NEWPIPE_VERSION_CODE = 1017
// TidePipe: upstream version (0.29.3) + TidePipe release suffix.
const val NEWPIPE_VERSION_NAME = "0.29.3-tide.1"

const val NEWPIPE_APPLICATION_ID_OLD = "org.schabi.newpipe"
const val NEWPIPE_APPLICATION_ID_NEW = "net.newpipe.app"

// TidePipe: distinct application id so TidePipe installs side-by-side with
// NewPipe and never collides with upstream data/signing. The Gradle
// namespace remains org.schabi.newpipe (R/class package unchanged).
const val TIDEPIPE_APPLICATION_ID = "org.tidepipe"
