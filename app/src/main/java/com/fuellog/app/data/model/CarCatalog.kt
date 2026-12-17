package com.fuellog.app.data.model

import androidx.annotation.DrawableRes
import com.fuellog.app.R
import java.util.Locale

enum class CarBodyStyle(@DrawableRes val backgroundRes: Int) {
    HATCHBACK(R.drawable.bg_car_hatchback),
    SEDAN(R.drawable.bg_car_sedan),
    SUV(R.drawable.bg_car_suv),
    PICKUP(R.drawable.bg_car_pickup),
    EV(R.drawable.bg_car_ev),
    MPV(R.drawable.bg_car_mpv)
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
    val defaultFuelType: FuelType = FuelType.GASOHOL_95,
    val defaultTankLiters: Double? = null
)

object CarCatalog {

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
        CarBrandInfo("tesla", "Tesla", 0xFF0F172A),
        CarBrandInfo("bmw", "BMW", 0xFF1E40AF),
        CarBrandInfo("mercedes", "Mercedes-Benz", 0xFF1E293B)
    )

    val models: List<CarModelSpec> = listOf(
        // Mazda
        CarModelSpec("mazda_2", "mazda", "Mazda 2", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 35.0),
        CarModelSpec("mazda_3", "mazda", "Mazda 3", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 51.0),
        CarModelSpec("mazda_cx3", "mazda", "Mazda CX-3", CarBodyStyle.SUV, FuelType.GASOHOL_95, 48.0),
        CarModelSpec("mazda_cx30", "mazda", "Mazda CX-30", CarBodyStyle.SUV, FuelType.GASOHOL_95, 51.0),
        CarModelSpec("mazda_cx5", "mazda", "Mazda CX-5", CarBodyStyle.SUV, FuelType.GASOHOL_95, 56.0),
        CarModelSpec("mazda_bt50", "mazda", "Mazda BT-50", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 76.0),

        // Honda
        CarModelSpec("honda_civic", "honda", "Honda Civic", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 47.0),
        CarModelSpec("honda_city", "honda", "Honda City", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 40.0),
        CarModelSpec("honda_city_hb", "honda", "Honda City Hatchback", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 40.0),
        CarModelSpec("honda_jazz", "honda", "Honda Jazz", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 40.0),
        CarModelSpec("honda_hrv", "honda", "Honda HR-V", CarBodyStyle.SUV, FuelType.HYBRID, 40.0),
        CarModelSpec("honda_crv", "honda", "Honda CR-V", CarBodyStyle.SUV, FuelType.GASOHOL_95, 57.0),
        CarModelSpec("honda_accord", "honda", "Honda Accord", CarBodyStyle.SEDAN, FuelType.HYBRID, 48.0),
        CarModelSpec("honda_brv", "honda", "Honda BR-V", CarBodyStyle.MPV, FuelType.GASOHOL_95, 42.0),

        // Toyota
        CarModelSpec("toyota_yaris", "toyota", "Toyota Yaris", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 42.0),
        CarModelSpec("toyota_yaris_ativ", "toyota", "Toyota Yaris ATIV", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 40.0),
        CarModelSpec("toyota_altis", "toyota", "Toyota Corolla Altis", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 50.0),
        CarModelSpec("toyota_cross", "toyota", "Toyota Corolla Cross", CarBodyStyle.SUV, FuelType.HYBRID, 36.0),
        CarModelSpec("toyota_camry", "toyota", "Toyota Camry", CarBodyStyle.SEDAN, FuelType.HYBRID, 50.0),
        CarModelSpec("toyota_fortuner", "toyota", "Toyota Fortuner", CarBodyStyle.SUV, FuelType.DIESEL_B7, 80.0),
        CarModelSpec("toyota_hilux", "toyota", "Toyota Hilux Revo", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 80.0),
        CarModelSpec("toyota_veloz", "toyota", "Toyota Veloz", CarBodyStyle.MPV, FuelType.GASOHOL_95, 43.0),

        // Isuzu
        CarModelSpec("isuzu_dmax", "isuzu", "Isuzu D-Max", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 76.0),
        CarModelSpec("isuzu_mux", "isuzu", "Isuzu MU-X", CarBodyStyle.SUV, FuelType.DIESEL_B7, 80.0),

        // Mitsubishi
        CarModelSpec("mitsubishi_xpander", "mitsubishi", "Mitsubishi Xpander", CarBodyStyle.MPV, FuelType.GASOHOL_95, 45.0),
        CarModelSpec("mitsubishi_triton", "mitsubishi", "Mitsubishi Triton", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 75.0),
        CarModelSpec("mitsubishi_pajero", "mitsubishi", "Mitsubishi Pajero Sport", CarBodyStyle.SUV, FuelType.DIESEL_B7, 68.0),
        CarModelSpec("mitsubishi_attrage", "mitsubishi", "Mitsubishi Attrage", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 42.0),
        CarModelSpec("mitsubishi_mirage", "mitsubishi", "Mitsubishi Mirage", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 35.0),

        // Nissan
        CarModelSpec("nissan_almera", "nissan", "Nissan Almera", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 35.0),
        CarModelSpec("nissan_kicks", "nissan", "Nissan Kicks e-POWER", CarBodyStyle.SUV, FuelType.HYBRID, 41.0),
        CarModelSpec("nissan_navara", "nissan", "Nissan Navara", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 80.0),
        CarModelSpec("nissan_terra", "nissan", "Nissan Terra", CarBodyStyle.SUV, FuelType.DIESEL_B7, 78.0),

        // Ford
        CarModelSpec("ford_ranger", "ford", "Ford Ranger", CarBodyStyle.PICKUP, FuelType.DIESEL_B7, 80.0),
        CarModelSpec("ford_everest", "ford", "Ford Everest", CarBodyStyle.SUV, FuelType.DIESEL_B7, 80.0),

        // BYD
        CarModelSpec("byd_seal", "byd", "BYD Seal", CarBodyStyle.EV, FuelType.HYBRID, null),
        CarModelSpec("byd_atto3", "byd", "BYD Atto 3", CarBodyStyle.SUV, FuelType.HYBRID, null),
        CarModelSpec("byd_dolphin", "byd", "BYD Dolphin", CarBodyStyle.HATCHBACK, FuelType.HYBRID, null),

        // MG
        CarModelSpec("mg_4", "mg", "MG4 Electric", CarBodyStyle.EV, FuelType.HYBRID, null),
        CarModelSpec("mg_zs", "mg", "MG ZS", CarBodyStyle.SUV, FuelType.GASOHOL_95, 48.0),
        CarModelSpec("mg_5", "mg", "MG5", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 45.0),

        // Suzuki
        CarModelSpec("suzuki_swift", "suzuki", "Suzuki Swift", CarBodyStyle.HATCHBACK, FuelType.GASOHOL_95, 37.0),
        CarModelSpec("suzuki_ertiga", "suzuki", "Suzuki Ertiga", CarBodyStyle.MPV, FuelType.HYBRID, 45.0),
        CarModelSpec("suzuki_xl7", "suzuki", "Suzuki XL7", CarBodyStyle.MPV, FuelType.HYBRID, 45.0),

        // Tesla
        CarModelSpec("tesla_model3", "tesla", "Tesla Model 3", CarBodyStyle.EV, FuelType.HYBRID, null),
        CarModelSpec("tesla_modely", "tesla", "Tesla Model Y", CarBodyStyle.SUV, FuelType.HYBRID, null),

        // BMW
        CarModelSpec("bmw_3series", "bmw", "BMW Series 3", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 59.0),
        CarModelSpec("bmw_x1", "bmw", "BMW X1 / X3", CarBodyStyle.SUV, FuelType.GASOHOL_95, 60.0),

        // Mercedes-Benz
        CarModelSpec("mercedes_cclass", "mercedes", "Mercedes-Benz C-Class", CarBodyStyle.SEDAN, FuelType.GASOHOL_95, 66.0),
        CarModelSpec("mercedes_glc", "mercedes", "Mercedes-Benz GLC", CarBodyStyle.SUV, FuelType.HYBRID, 62.0)
    )

    fun modelsForBrand(brandId: String): List<CarModelSpec> =
        models.filter { it.brandId == brandId }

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

    @DrawableRes
    fun backgroundDrawableFor(vehicle: Vehicle): Int {
        val spec = findModel(vehicle.modelKey)
            ?: detectModelFromText(vehicle.name, vehicle.makeModel, vehicle.brand)
        return spec?.bodyStyle?.backgroundRes ?: CarBodyStyle.SEDAN.backgroundRes
    }
}
