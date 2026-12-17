package com.fuellog.app.data.model

import androidx.annotation.DrawableRes
import com.fuellog.app.R
import java.util.Locale

enum class CarBodyStyle(val thLabel: String, val enLabel: String) {
    HATCHBACK("แฮทช์แบ็ก", "Hatchback"),
    SEDAN("ซีดาน", "Sedan"),
    CROSSOVER("ครอสโอเวอร์ / CUV", "Crossover"),
    SUV("เอสยูวี", "SUV"),
    PICKUP("กระบะ 4 ประตู", "Pickup Truck"),
    EV_FASTBACK("รถไฟฟ้า Fastback", "EV Fastback"),
    MPV("รถครอบครัว MPV", "Family MPV")
}

data class CarBrandInfo(
    val id: String,
    val displayName: String,
    val badgeColorHex: Long
)

data class CarModelSpec(
    val key: String,
    val brandId: String,
    val modelName: String,
    val bodyStyle: CarBodyStyle,
    @DrawableRes val imageRes: Int,
    val defaultFuelType: FuelType = FuelType.GASOHOL_95,
    val defaultTankLiters: Double? = null,
    val defaultPaintHex: Long = 0xFF64748B
)

object CarCatalog {

    val carPaintPalette: List<Pair<String, Long>> = listOf(
        "Soul Red" to 0xFFB91C1C,
        "Pearl White" to 0xFFE2E8F0,
        "Sonic Silver" to 0xFF94A3B8,
        "Graphite" to 0xFF334155,
        "Obsidian" to 0xFF18181B,
        "Deep Blue" to 0xFF1D4ED8,
        "Ice Blue" to 0xFF0284C7,
        "Emerald" to 0xFF0F766E,
        "Champagne" to 0xFFB45309
    )

    val brands: List<CarBrandInfo> = listOf(
        CarBrandInfo("mazda", "Mazda", 0xFFB91C1C),
        CarBrandInfo("honda", "Honda", 0xFFDC2626),
        CarBrandInfo("toyota", "Toyota", 0xFF991B1B),
        CarBrandInfo("isuzu", "Isuzu", 0xFFC2410C),
        CarBrandInfo("mitsubishi", "Mitsubishi", 0xFFB91C1C),
        CarBrandInfo("nissan", "Nissan", 0xFF334155),
        CarBrandInfo("ford", "Ford", 0xFF1D4ED8),
        CarBrandInfo("byd", "BYD", 0xFF0284C7),
        CarBrandInfo("mg", "MG", 0xFFBE123C),
        CarBrandInfo("suzuki", "Suzuki", 0xFF2563EB),
        CarBrandInfo("tesla", "Tesla", 0xFF18181B),
        CarBrandInfo("bmw", "BMW", 0xFF1E40AF),
        CarBrandInfo("mercedes", "Mercedes-Benz", 0xFF1E293B)
    )

    val models: List<CarModelSpec> = listOf(
        // Mazda
        CarModelSpec("mazda_2", "mazda", "Mazda 2", CarBodyStyle.HATCHBACK, R.drawable.car_mazda2, FuelType.GASOHOL_95, 35.0, 0xFFB91C1C),
        CarModelSpec("mazda_3", "mazda", "Mazda 3", CarBodyStyle.SEDAN, R.drawable.car_mazda2, FuelType.GASOHOL_95, 51.0, 0xFFB91C1C),
        CarModelSpec("mazda_cx3", "mazda", "Mazda CX-3", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.GASOHOL_95, 48.0, 0xFF94A3B8),
        CarModelSpec("mazda_cx30", "mazda", "Mazda CX-30", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.GASOHOL_95, 51.0, 0xFFB91C1C),
        CarModelSpec("mazda_cx5", "mazda", "Mazda CX-5", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.GASOHOL_95, 56.0, 0xFF334155),
        CarModelSpec("mazda_bt50", "mazda", "Mazda BT-50", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 76.0, 0xFF334155),

        // Honda
        CarModelSpec("honda_civic", "honda", "Honda Civic", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 47.0, 0xFF94A3B8),
        CarModelSpec("honda_city", "honda", "Honda City", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 40.0, 0xFFE2E8F0),
        CarModelSpec("honda_city_hb", "honda", "Honda City Hatchback", CarBodyStyle.HATCHBACK, R.drawable.car_toyota_yaris, FuelType.GASOHOL_95, 40.0, 0xFF94A3B8),
        CarModelSpec("honda_jazz", "honda", "Honda Jazz", CarBodyStyle.HATCHBACK, R.drawable.car_toyota_yaris, FuelType.GASOHOL_95, 40.0, 0xFF0284C7),
        CarModelSpec("honda_hrv", "honda", "Honda HR-V", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.HYBRID, 40.0, 0xFFE2E8F0),
        CarModelSpec("honda_crv", "honda", "Honda CR-V", CarBodyStyle.SUV, R.drawable.car_honda_hrv, FuelType.GASOHOL_95, 57.0, 0xFF334155),
        CarModelSpec("honda_accord", "honda", "Honda Accord", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.HYBRID, 48.0, 0xFF18181B),
        CarModelSpec("honda_brv", "honda", "Honda BR-V", CarBodyStyle.MPV, R.drawable.car_mitsubishi_xpander, FuelType.GASOHOL_95, 42.0, 0xFF94A3B8),

        // Toyota
        CarModelSpec("toyota_yaris", "toyota", "Toyota Yaris", CarBodyStyle.HATCHBACK, R.drawable.car_toyota_yaris, FuelType.GASOHOL_95, 42.0, 0xFFE2E8F0),
        CarModelSpec("toyota_yaris_ativ", "toyota", "Toyota Yaris ATIV", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 40.0, 0xFF94A3B8),
        CarModelSpec("toyota_altis", "toyota", "Toyota Corolla Altis", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 50.0, 0xFFE2E8F0),
        CarModelSpec("toyota_cross", "toyota", "Toyota Corolla Cross", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.HYBRID, 36.0, 0xFF334155),
        CarModelSpec("toyota_camry", "toyota", "Toyota Camry", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.HYBRID, 50.0, 0xFF18181B),
        CarModelSpec("toyota_fortuner", "toyota", "Toyota Fortuner", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.DIESEL_B7, 80.0, 0xFFE2E8F0),
        CarModelSpec("toyota_hilux", "toyota", "Toyota Hilux Revo", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 80.0, 0xFF334155),
        CarModelSpec("toyota_veloz", "toyota", "Toyota Veloz", CarBodyStyle.MPV, R.drawable.car_mitsubishi_xpander, FuelType.GASOHOL_95, 43.0, 0xFF94A3B8),

        // Isuzu
        CarModelSpec("isuzu_dmax", "isuzu", "Isuzu D-Max", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 76.0, 0xFF334155),
        CarModelSpec("isuzu_mux", "isuzu", "Isuzu MU-X", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.DIESEL_B7, 80.0, 0xFFE2E8F0),

        // Mitsubishi
        CarModelSpec("mitsubishi_xpander", "mitsubishi", "Mitsubishi Xpander", CarBodyStyle.MPV, R.drawable.car_mitsubishi_xpander, FuelType.GASOHOL_95, 45.0, 0xFF94A3B8),
        CarModelSpec("mitsubishi_triton", "mitsubishi", "Mitsubishi Triton", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 75.0, 0xFF334155),
        CarModelSpec("mitsubishi_pajero", "mitsubishi", "Mitsubishi Pajero Sport", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.DIESEL_B7, 68.0, 0xFF18181B),
        CarModelSpec("mitsubishi_attrage", "mitsubishi", "Mitsubishi Attrage", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 42.0, 0xFF94A3B8),
        CarModelSpec("mitsubishi_mirage", "mitsubishi", "Mitsubishi Mirage", CarBodyStyle.HATCHBACK, R.drawable.car_mazda2, FuelType.GASOHOL_95, 35.0, 0xFFB91C1C),

        // Nissan
        CarModelSpec("nissan_almera", "nissan", "Nissan Almera", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 35.0, 0xFF1D4ED8),
        CarModelSpec("nissan_kicks", "nissan", "Nissan Kicks e-POWER", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.HYBRID, 41.0, 0xFF0284C7),
        CarModelSpec("nissan_navara", "nissan", "Nissan Navara", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 80.0, 0xFF334155),
        CarModelSpec("nissan_terra", "nissan", "Nissan Terra", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.DIESEL_B7, 78.0, 0xFF18181B),

        // Ford
        CarModelSpec("ford_ranger", "ford", "Ford Ranger", CarBodyStyle.PICKUP, R.drawable.car_toyota_hilux, FuelType.DIESEL_B7, 80.0, 0xFF1D4ED8),
        CarModelSpec("ford_everest", "ford", "Ford Everest", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.DIESEL_B7, 80.0, 0xFF334155),

        // BYD
        CarModelSpec("byd_seal", "byd", "BYD Seal", CarBodyStyle.EV_FASTBACK, R.drawable.car_byd_seal, FuelType.HYBRID, null, 0xFF0284C7),
        CarModelSpec("byd_atto3", "byd", "BYD Atto 3", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.HYBRID, null, 0xFFE2E8F0),
        CarModelSpec("byd_dolphin", "byd", "BYD Dolphin", CarBodyStyle.HATCHBACK, R.drawable.car_toyota_yaris, FuelType.HYBRID, null, 0xFF0284C7),

        // MG
        CarModelSpec("mg_4", "mg", "MG4 Electric", CarBodyStyle.EV_FASTBACK, R.drawable.car_byd_seal, FuelType.HYBRID, null, 0xFF0284C7),
        CarModelSpec("mg_zs", "mg", "MG ZS", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.GASOHOL_95, 48.0, 0xFFB91C1C),
        CarModelSpec("mg_5", "mg", "MG5", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 45.0, 0xFFB45309),

        // Suzuki
        CarModelSpec("suzuki_swift", "suzuki", "Suzuki Swift", CarBodyStyle.HATCHBACK, R.drawable.car_toyota_yaris, FuelType.GASOHOL_95, 37.0, 0xFF1D4ED8),
        CarModelSpec("suzuki_ertiga", "suzuki", "Suzuki Ertiga", CarBodyStyle.MPV, R.drawable.car_mitsubishi_xpander, FuelType.HYBRID, 45.0, 0xFF94A3B8),
        CarModelSpec("suzuki_xl7", "suzuki", "Suzuki XL7", CarBodyStyle.MPV, R.drawable.car_mitsubishi_xpander, FuelType.HYBRID, 45.0, 0xFFB45309),

        // Tesla
        CarModelSpec("tesla_model3", "tesla", "Tesla Model 3", CarBodyStyle.EV_FASTBACK, R.drawable.car_tesla_model3, FuelType.HYBRID, null, 0xFFE2E8F0),
        CarModelSpec("tesla_modely", "tesla", "Tesla Model Y", CarBodyStyle.CROSSOVER, R.drawable.car_tesla_model3, FuelType.HYBRID, null, 0xFF334155),

        // BMW
        CarModelSpec("bmw_3series", "bmw", "BMW Series 3", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 59.0, 0xFF1D4ED8),
        CarModelSpec("bmw_x1", "bmw", "BMW X1 / X3", CarBodyStyle.CROSSOVER, R.drawable.car_honda_hrv, FuelType.GASOHOL_95, 60.0, 0xFF334155),

        // Mercedes-Benz
        CarModelSpec("mercedes_cclass", "mercedes", "Mercedes-Benz C-Class", CarBodyStyle.SEDAN, R.drawable.car_honda_civic, FuelType.GASOHOL_95, 66.0, 0xFF94A3B8),
        CarModelSpec("mercedes_glc", "mercedes", "Mercedes-Benz GLC", CarBodyStyle.SUV, R.drawable.car_toyota_fortuner, FuelType.HYBRID, 62.0, 0xFF18181B)
    )

    fun modelsForBrand(brandId: String): List<CarModelSpec> =
        models.filter { it.brandId.equals(brandId, true) }

    fun findBrand(brandId: String): CarBrandInfo? =
        brands.firstOrNull { it.id.equals(brandId, true) || it.displayName.equals(brandId, true) }

    fun findModel(modelKey: String): CarModelSpec? =
        models.firstOrNull { it.key == modelKey }

    fun detectModelFromText(vararg texts: String): CarModelSpec? {
        val combined = texts.joinToString(" ").lowercase(Locale.US)
        if (combined.isBlank()) return null

        return when {
            combined.contains("mazda2") || combined.contains("mazda 2") -> findModel("mazda_2")
            combined.contains("mazda3") || combined.contains("mazda 3") -> findModel("mazda_3")
            combined.contains("cx-30") || combined.contains("cx30") -> findModel("mazda_cx30")
            combined.contains("cx-3") || combined.contains("cx3") -> findModel("mazda_cx3")
            combined.contains("cx-5") || combined.contains("cx5") -> findModel("mazda_cx5")
            combined.contains("bt-50") || combined.contains("bt50") -> findModel("mazda_bt50")
            combined.contains("civic") -> findModel("honda_civic")
            combined.contains("city") && combined.contains("hatch") -> findModel("honda_city_hb")
            combined.contains("city") -> findModel("honda_city")
            combined.contains("jazz") -> findModel("honda_jazz")
            combined.contains("hr-v") || combined.contains("hrv") -> findModel("honda_hrv")
            combined.contains("cr-v") || combined.contains("crv") -> findModel("honda_crv")
            combined.contains("accord") -> findModel("honda_accord")
            combined.contains("br-v") || combined.contains("brv") -> findModel("honda_brv")
            combined.contains("fortuner") -> findModel("toyota_fortuner")
            combined.contains("hilux") || combined.contains("revo") -> findModel("toyota_hilux")
            combined.contains("yaris") && combined.contains("ativ") -> findModel("toyota_yaris_ativ")
            combined.contains("yaris") -> findModel("toyota_yaris")
            combined.contains("altis") -> findModel("toyota_altis")
            combined.contains("corolla cross") -> findModel("toyota_cross")
            combined.contains("camry") -> findModel("toyota_camry")
            combined.contains("veloz") -> findModel("toyota_veloz")
            combined.contains("d-max") || combined.contains("dmax") -> findModel("isuzu_dmax")
            combined.contains("mu-x") || combined.contains("mux") -> findModel("isuzu_mux")
            combined.contains("xpander") -> findModel("mitsubishi_xpander")
            combined.contains("triton") -> findModel("mitsubishi_triton")
            combined.contains("pajero") -> findModel("mitsubishi_pajero")
            combined.contains("almera") -> findModel("nissan_almera")
            combined.contains("kicks") -> findModel("nissan_kicks")
            combined.contains("navara") -> findModel("nissan_navara")
            combined.contains("ranger") -> findModel("ford_ranger")
            combined.contains("everest") -> findModel("ford_everest")
            combined.contains("seal") -> findModel("byd_seal")
            combined.contains("atto") -> findModel("byd_atto3")
            combined.contains("dolphin") -> findModel("byd_dolphin")
            combined.contains("mg4") -> findModel("mg_4")
            combined.contains("swift") -> findModel("suzuki_swift")
            combined.contains("ertiga") -> findModel("suzuki_ertiga")
            combined.contains("model 3") -> findModel("tesla_model3")
            combined.contains("model y") -> findModel("tesla_modely")
            else -> null
        }
    }

    fun bodyStyleFor(vehicle: Vehicle): CarBodyStyle {
        val spec = findModel(vehicle.modelKey)
            ?: detectModelFromText(vehicle.name, vehicle.makeModel, vehicle.brand)
        return spec?.bodyStyle ?: CarBodyStyle.SEDAN
    }

    @DrawableRes
    fun imageResFor(vehicle: Vehicle): Int {
        val spec = findModel(vehicle.modelKey)
            ?: detectModelFromText(vehicle.name, vehicle.makeModel, vehicle.brand)
        return spec?.imageRes ?: imageResForBodyStyle(bodyStyleFor(vehicle))
    }

    @DrawableRes
    fun imageResForModel(modelKey: String, bodyStyle: CarBodyStyle = CarBodyStyle.SEDAN): Int {
        return findModel(modelKey)?.imageRes ?: imageResForBodyStyle(bodyStyle)
    }

    @DrawableRes
    fun imageResForBodyStyle(bodyStyle: CarBodyStyle): Int = when (bodyStyle) {
        CarBodyStyle.HATCHBACK -> R.drawable.car_mazda2
        CarBodyStyle.SEDAN -> R.drawable.car_honda_civic
        CarBodyStyle.CROSSOVER -> R.drawable.car_honda_hrv
        CarBodyStyle.SUV -> R.drawable.car_toyota_fortuner
        CarBodyStyle.PICKUP -> R.drawable.car_toyota_hilux
        CarBodyStyle.EV_FASTBACK -> R.drawable.car_byd_seal
        CarBodyStyle.MPV -> R.drawable.car_mitsubishi_xpander
    }
}
