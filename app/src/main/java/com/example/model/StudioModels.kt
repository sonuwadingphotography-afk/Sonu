package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

enum class AppLanguage {
    GUJARATI,
    ENGLISH,
}

enum class StudioTab {
    STUDIO,
    GALLERY,
    BOOKING,
    ACCOUNT,
    ADMIN,
}

enum class ServiceType(
    val bookingValue: String,
    @StringRes val titleRes: Int,
) {
    WEDDING("Wedding", R.string.service_wedding_title),
    PRE_WEDDING("Pre-Wedding", R.string.service_prewedding_title),
    PORTRAIT("Portrait", R.string.service_portrait_title),
    CINEMATIC_VIDEO("Cinematic Video", R.string.service_cinematic_title),
    OTHER("Other", R.string.service_other_title),
}

data class StudioPackage(
    val name: String,
    val priceInr: Long,
    val serviceType: ServiceType,
)

data class ServiceOffer(
    val type: ServiceType,
    @DrawableRes val imageRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val subtitleGuRes: Int,
    @StringRes val subtitleEnRes: Int,
    @StringRes val descriptionGuRes: Int,
    @StringRes val descriptionEnRes: Int,
    val highlightsGu: List<String>,
    val highlightsEn: List<String>,
    val durationGu: String,
    val durationEn: String,
)

data class PortfolioItem(
    val id: String,
    val category: ServiceType,
    @DrawableRes val imageRes: Int,
    val titleGu: String,
    val titleEn: String,
    val subtitleGu: String,
    val subtitleEn: String,
    val isFeaturedWide: Boolean = false,
)

data class StudioPillar(
    val titleGu: String,
    val titleEn: String,
    val detailGu: String,
    val detailEn: String,
    val metric: String,
)

data class BookingFormState(
    val customerName: String = "",
    val phoneNumber: String = "",
    val selectedService: ServiceType = ServiceType.WEDDING,
    val selectedPackage: StudioPackage = StudioCatalog.defaultPackageFor(ServiceType.WEDDING),
    val eventDateMillis: Long? = null,
    val details: String = "",
    val showNameError: Boolean = false,
    val showPhoneError: Boolean = false,
)

object StudioCatalog {
    val packages: List<StudioPackage> = listOf(
        StudioPackage("Royal Gold Wedding", 75000L, ServiceType.WEDDING),
        StudioPackage("Classic Wedding", 45000L, ServiceType.WEDDING),
        StudioPackage("Golden Hour Pre-Wedding", 35000L, ServiceType.PRE_WEDDING),
        StudioPackage("Destination Pre-Wedding", 55000L, ServiceType.PRE_WEDDING),
        StudioPackage("Family Portrait Studio", 12000L, ServiceType.PORTRAIT),
        StudioPackage("Editorial Portrait", 18000L, ServiceType.PORTRAIT),
        StudioPackage("4K Cinema Highlight Film", 40000L, ServiceType.CINEMATIC_VIDEO),
        StudioPackage("Full Event Cinema + Drone", 65000L, ServiceType.CINEMATIC_VIDEO),
        StudioPackage("Custom Studio Package", 20000L, ServiceType.OTHER),
    )

    fun packagesFor(serviceType: ServiceType): List<StudioPackage> {
        val matching = packages.filter { it.serviceType == serviceType }
        val custom = StudioPackage("Custom Package", 0L, serviceType)
        return matching + custom
    }

    fun defaultPackageFor(serviceType: ServiceType): StudioPackage {
        return packages.firstOrNull { it.serviceType == serviceType }
            ?: StudioPackage("Custom Package", 0L, serviceType)
    }
    val services: List<ServiceOffer> = listOf(
        ServiceOffer(
            type = ServiceType.WEDDING,
            imageRes = R.drawable.img_service_wedding,
            titleRes = R.string.service_wedding_title,
            subtitleGuRes = R.string.service_wedding_subtitle_gu,
            subtitleEnRes = R.string.service_wedding_subtitle_en,
            descriptionGuRes = R.string.service_wedding_desc_gu,
            descriptionEnRes = R.string.service_wedding_desc_en,
            highlightsGu = listOf(
                "કેન્ડિડ અને ટ્રેડિશનલ ફોટોગ્રાફી",
                "હલ્દી, સંગીત, મંડપ અને રિસેપ્શન કવરેજ",
                "પ્રીમિયમ હાર્ડબાઉન્ડ વેડિંગ આલ્બમ",
                "તમામ એડિટેડ હાઇ-રિઝોલ્યુશન ફોટોઝ",
            ),
            highlightsEn = listOf(
                "Candid & traditional full-day coverage",
                "Haldi, Sangeet, Mandap & Reception",
                "Handcrafted luxury wedding photo album",
                "Color-graded high-resolution digital gallery",
            ),
            durationGu = "૧ થી ૩ દિવસનું સંપૂર્ણ કવરેજ",
            durationEn = "1 to 3 days full coverage",
        ),
        ServiceOffer(
            type = ServiceType.PRE_WEDDING,
            imageRes = R.drawable.img_service_prewedding,
            titleRes = R.string.service_prewedding_title,
            subtitleGuRes = R.string.service_prewedding_subtitle_gu,
            subtitleEnRes = R.string.service_prewedding_subtitle_en,
            descriptionGuRes = R.string.service_prewedding_desc_gu,
            descriptionEnRes = R.string.service_prewedding_desc_en,
            highlightsGu = listOf(
                "ગોલ્ડન અવર અને હેરિટેજ લોકેશન શૂટ",
                "કપલ પોઝ અને સ્ટાઇલિંગ ગાઇડન્સ",
                "રોમેન્ટિક ટીઝર રીલ અને પોસ્ટર્સ",
                "સોશિયલ મીડિયા રેડી એડિટેડ ફોટોઝ",
            ),
            highlightsEn = listOf(
                "Golden-hour heritage & outdoor locations",
                "Natural posing & styling guidance",
                "Save-the-date reels & signature portraits",
                "Curated print-ready & social digital edits",
            ),
            durationGu = "અડધો કે સંપૂર્ણ દિવસ શૂટ",
            durationEn = "Half-day or full-day shoot",
        ),
        ServiceOffer(
            type = ServiceType.PORTRAIT,
            imageRes = R.drawable.img_service_portrait,
            titleRes = R.string.service_portrait_title,
            subtitleGuRes = R.string.service_portrait_subtitle_gu,
            subtitleEnRes = R.string.service_portrait_subtitle_en,
            descriptionGuRes = R.string.service_portrait_desc_gu,
            descriptionEnRes = R.string.service_portrait_desc_en,
            highlightsGu = listOf(
                "ફેમિલી, બેબી અને મેટરનિટી ફોટોશૂટ",
                "પ્રોફેશનલ સ્ટુડિયો અને નેચરલ લાઇટિંગ",
                "ફાઇન-આર્ટ રિટચિંગ અને કલર ગ્રેડિંગ",
                "ફ્રેમ અને પ્રિન્ટ માટે તૈયાર ફાઇલ્સ",
            ),
            highlightsEn = listOf(
                "Family, maternity, baby & personal portraits",
                "Warm studio & natural-light setups",
                "Fine-art editorial retouching & grading",
                "Wall-frame & print-ready master files",
            ),
            durationGu = "૨ થી ૪ કલાકનું સેશન",
            durationEn = "2 to 4 hour tailored session",
        ),
        ServiceOffer(
            type = ServiceType.CINEMATIC_VIDEO,
            imageRes = R.drawable.img_service_cinematic,
            titleRes = R.string.service_cinematic_title,
            subtitleGuRes = R.string.service_cinematic_subtitle_gu,
            subtitleEnRes = R.string.service_cinematic_subtitle_en,
            descriptionGuRes = R.string.service_cinematic_desc_gu,
            descriptionEnRes = R.string.service_cinematic_desc_en,
            highlightsGu = listOf(
                "૪K સિનેમેટિક કેમેરા અને ગિમ્બલ શૂટ",
                "ડ્રોન એરિયલ વેન્યુ શોટ્સ",
                "૩-૫ મિનિટની ઇમોશનલ હાઇલાઇટ ફિલ્મ",
                "સંગીત સાથે પ્રોફેશનલ કલર ગ્રેડિંગ",
            ),
            highlightsEn = listOf(
                "4K cinema cameras & stabilized rigs",
                "Aerial drone venue & baraat visuals",
                "3–5 min emotional wedding highlight film",
                "Custom sound design & cinematic grading",
            ),
            durationGu = "ફુલ ઇવેન્ટ અને હાઇલાઇટ એડિટ",
            durationEn = "Full event + highlight film edit",
        ),
    )

    val portfolioItems: List<PortfolioItem> = listOf(
        PortfolioItem(
            id = "cinema_mandap",
            category = ServiceType.CINEMATIC_VIDEO,
            imageRes = R.drawable.img_service_cinematic,
            titleGu = "શાહી મંડપ સિનેમા ફિલ્મ",
            titleEn = "Candlelit Mandap Cinema",
            subtitleGu = "૪K સિનેમેટિક હાઇલાઇટ્સ અને ગોલ્ડન બોકેહ",
            subtitleEn = "4K wedding cinema with warm twilight bokeh",
            isFeaturedWide = true,
        ),
        PortfolioItem(
            id = "royal_wedding",
            category = ServiceType.WEDDING,
            imageRes = R.drawable.img_service_wedding,
            titleGu = "લગ્નની સોનેરી ક્ષણ",
            titleEn = "Twilight Wedding Vows",
            subtitleGu = "કેન્ડિડ બ્રાઇડલ અને કપલ ફોટોગ્રાફી",
            subtitleEn = "Candid bridal & couple portraiture",
        ),
        PortfolioItem(
            id = "heritage_prewedding",
            category = ServiceType.PRE_WEDDING,
            imageRes = R.drawable.img_service_prewedding,
            titleGu = "હેરિટેજ પ્રી-વેડિંગ",
            titleEn = "Golden Hour Heritage Story",
            subtitleGu = "સૂર્યાસ્તના પ્રકાશમાં રોમેન્ટિક કપલ શૂટ",
            subtitleEn = "Sunset couple story under sandstone arches",
        ),
        PortfolioItem(
            id = "studio_portrait",
            category = ServiceType.PORTRAIT,
            imageRes = R.drawable.img_service_portrait,
            titleGu = "ફેમિલી સ્ટુડિયો પોર્ટ્રેટ",
            titleEn = "Timeless Family Portrait",
            subtitleGu = "રેમ્બ્રાન્ડ્ટ લાઇટિંગ સાથે ક્લાસિક પોર્ટ્રેટ",
            subtitleEn = "Classic Rembrandt-lit studio portrait",
        ),
    )

    val pillars: List<StudioPillar> = listOf(
        StudioPillar(
            titleGu = "૪K સિનેમા",
            titleEn = "4K Cinema",
            detailGu = "અલ્ટ્રા-એચડી ફિલ્મ અને ક્રિસ્પ કેન્ડિડ શોટ્સ",
            detailEn = "Cinema-grade lenses & crisp color",
            metric = "4K",
        ),
        StudioPillar(
            titleGu = "ઝડપી ડિલિવરી",
            titleEn = "Fast Delivery",
            detailGu = "ટીઝર રીલ અને હાઇ-રિઝોલ્યુશન ગેલેરી",
            detailEn = "Teaser reels & curated albums",
            metric = "100%",
        ),
        StudioPillar(
            titleGu = "સીધો સંપર્ક",
            titleEn = "Direct Care",
            detailGu = "તમારા શૂટ માટે પર્સનલ પ્લાનિંગ",
            detailEn = "Personal shoot planning via WhatsApp",
            metric = "24/7",
        ),
    )
}
