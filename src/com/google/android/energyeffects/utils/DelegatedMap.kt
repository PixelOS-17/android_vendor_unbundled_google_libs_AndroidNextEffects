/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.utils

/** A mutable map that calls [changeListener] whenever a put changes the value of a key. */
class DelegatedMap<K, V>(map: Map<K, V>, private val changeListener: (K, V) -> Unit) :
    AbstractMutableMap<K, V>() {
    private val internalMap = LinkedHashMap(map)

    override val entries: MutableSet<MutableMap.MutableEntry<K, V>>
        get() = internalMap.entries

    override fun get(key: K): V? = internalMap[key]

    override fun put(key: K, value: V): V? {
        val oldValue = internalMap[key]
        internalMap[key] = value
        if (oldValue != value) {
            changeListener(key, value)
        }
        return internalMap[key]
    }
}
