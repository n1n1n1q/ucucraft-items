rootProject.name = "ucucraft-fishing"

// Item IDs and models come from the sibling Items plugin (required at runtime).
if (file("../ucucraft-items").isDirectory) includeBuild("../ucucraft-items")
// Optional at runtime: era gates, regions and belts, seasons and weather.
if (file("../ucucraft-countries").isDirectory) includeBuild("../ucucraft-countries")
if (file("../ucucraft-natural-resources").isDirectory) includeBuild("../ucucraft-natural-resources")
if (file("../ucucraft-weather").isDirectory) includeBuild("../ucucraft-weather")
