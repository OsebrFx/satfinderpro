package com.example.satfinderpro.data.model

data class Satellite(
    val name: String,
    val longitude: Double,
    val isEast: Boolean = true
) {
    val fullLongitude: Double
        get() = if (isEast) longitude else -longitude

    companion object {
        fun getPredefinedSatellites(): List<Satellite> {
            return listOf(
                Satellite("Nilesat", 7.0, false),
                Satellite("Astra", 19.2, true),
                Satellite("Eutelsat", 7.0, true),
                Satellite("Hotbird", 13.0, true),
                Satellite("Arabsat", 26.0, true),
                Satellite("Yamal", 90.0, true),
                Satellite("Intelsat", 64.0, false),
                Satellite("Telstar", 15.0, false)
            )
        }
    }
}
