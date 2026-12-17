package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

/**
 * حدود المحافظات المصرية (geoBoundaries gbOpen ADM1 مبسّطة) لتحديد المحافظة اللى النقطة جوّاها فعلًا.
 * البيانات محفوظة فى assets/governorates-eg.json — كل حلقة بشكل [خط العرض، خط الطول، ...].
 */
object GovernorateMap {

    private var rings: List<Pair<String, DoubleArray>>? = null

    fun ensure(context: Context) {
        if (rings != null) return
        val list = ArrayList<Pair<String, DoubleArray>>()
        runCatching {
            val txt = context.assets.open("governorates-eg.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(txt).getJSONArray("governorates")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.getString("name")
                val rs = o.getJSONArray("rings")
                for (j in 0 until rs.length()) {
                    val ra = rs.getJSONArray(j)
                    val d = DoubleArray(ra.length()) { ra.getDouble(it) }
                    if (d.size >= 8) list.add(name to d)
                }
            }
        }
        rings = list
    }

    /** اسم المحافظة اللى بتحتوى النقطة، أو null لو النقطة بره حدود مصر. */
    fun containing(lat: Double, lng: Double): String? {
        val rs = rings ?: return null
        for ((name, d) in rs) if (inside(lat, lng, d)) return name
        return null
    }

    private fun inside(lat: Double, lng: Double, d: DoubleArray): Boolean {
        var hit = false
        val n = d.size / 2
        var j = n - 1
        for (i in 0 until n) {
            val yi = d[i * 2]
            val xi = d[i * 2 + 1]
            val yj = d[j * 2]
            val xj = d[j * 2 + 1]
            if ((yi > lat) != (yj > lat)) {
                val xCut = (xj - xi) * (lat - yi) / (yj - yi) + xi
                if (lng < xCut) hit = !hit
            }
            j = i
        }
        return hit
    }
}
