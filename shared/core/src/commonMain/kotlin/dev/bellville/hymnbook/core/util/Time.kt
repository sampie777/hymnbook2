package dev.bellville.hymnbook.core.util

/** Epoch milliseconds. An expect/actual so the reducers stay free of platform time APIs. */
expect fun currentTimeMillis(): Long
