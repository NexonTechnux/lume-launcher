package app.lume.launcher

/** A city the setup can suggest: its time zone and the coordinates for weather. */
data class Place(
    val city: String,
    val country: String,
    val zone: String,
    val lat: Float,
    val lon: Float,
)

val places = listOf(
    Place("Roma", "Italia", "Europe/Rome", 41.90f, 12.50f),
    Place("Milano", "Italia", "Europe/Rome", 45.46f, 9.19f),
    Place("Parigi", "Francia", "Europe/Paris", 48.86f, 2.35f),
    Place("Londra", "Regno Unito", "Europe/London", 51.50f, -0.12f),
    Place("Berlino", "Germania", "Europe/Berlin", 52.52f, 13.40f),
    Place("Madrid", "Spagna", "Europe/Madrid", 40.42f, -3.70f),
    Place("Mosca", "Russia", "Europe/Moscow", 55.75f, 37.62f),
    Place("Istanbul", "Turchia", "Europe/Istanbul", 41.00f, 28.98f),
    Place("Il Cairo", "Egitto", "Africa/Cairo", 30.04f, 31.24f),
    Place("Lagos", "Nigeria", "Africa/Lagos", 6.52f, 3.38f),
    Place("Dubai", "Emirati", "Asia/Dubai", 25.20f, 55.27f),
    Place("Mumbai", "India", "Asia/Kolkata", 19.08f, 72.88f),
    Place("Pechino", "Cina", "Asia/Shanghai", 39.90f, 116.40f),
    Place("Shanghai", "Cina", "Asia/Shanghai", 31.23f, 121.47f),
    Place("Tokyo", "Giappone", "Asia/Tokyo", 35.68f, 139.69f),
    Place("Seul", "Corea", "Asia/Seoul", 37.57f, 126.98f),
    Place("Bangkok", "Thailandia", "Asia/Bangkok", 13.76f, 100.50f),
    Place("Singapore", "Singapore", "Asia/Singapore", 1.35f, 103.82f),
    Place("Sydney", "Australia", "Australia/Sydney", -33.87f, 151.20f),
    Place("New York", "USA", "America/New_York", 40.71f, -74.00f),
    Place("Los Angeles", "USA", "America/Los_Angeles", 34.05f, -118.24f),
    Place("Città del Messico", "Messico", "America/Mexico_City", 19.43f, -99.13f),
    Place("São Paulo", "Brasile", "America/Sao_Paulo", -23.55f, -46.63f),
    Place("Toronto", "Canada", "America/Toronto", 43.65f, -79.38f),
)

fun findPlace(query: String): List<Place> {
    if (query.isBlank()) return places
    return places.filter {
        it.city.contains(query, ignoreCase = true) ||
            it.country.contains(query, ignoreCase = true) ||
            it.zone.contains(query, ignoreCase = true)
    }
}
