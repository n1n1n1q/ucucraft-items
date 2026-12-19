rootProject.name = "ucucraft-fishing"

// Item IDs and models come from the Items plugin this folder sits in (required at runtime).
includeBuild("..")
// Optional at runtime: era gates, regions and belts, seasons and weather, from sibling checkouts
// next to ucucraft-items.
if (file("../../ucucraft-countries").isDirectory) includeBuild("../../ucucraft-countries")
if (file("../../ucucraft-natural-resources").isDirectory) includeBuild("../../ucucraft-natural-resources")
if (file("../../ucucraft-weather").isDirectory) includeBuild("../../ucucraft-weather")
