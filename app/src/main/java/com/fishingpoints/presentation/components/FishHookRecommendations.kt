package com.fishingpoints.presentation.components

data class FishHookRecommendation(
    val fishName: String,
    val minHook: String,
    val recommendedHook: String,
    val maxHook: String,
    val note: String
)
// Размеры крючков указаны ориентировочно, по международной нумерации (чем меньше номер, тем крупнее крючок)

val fishHookRecommendations = listOf(
    FishHookRecommendation(
        fishName = "Белый амур",
        minHook = "12",
        recommendedHook = "8",
        maxHook = "2",
        note = "Для крупного белого амура можно использовать №1/0–2/0"
    ),

    FishHookRecommendation(
        fishName = "Голавль",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупного голавля можно использовать №6–8"
    ),

    FishHookRecommendation(
        fishName = "Ерш",
        minHook = "18",
        recommendedHook = "16",
        maxHook = "12",
        note = "Для крупного ерша можно использовать №10–12"
    ),

    FishHookRecommendation(
        fishName = "Жерех",
        minHook = "10",
        recommendedHook = "6",
        maxHook = "2",
        note = "Для крупного жереха можно использовать №1–2/0"
    ),

    FishHookRecommendation(
        fishName = "Карась",
        minHook = "14",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупного карася можно использовать №8–10"
    ),

    FishHookRecommendation(
        fishName = "Карась серебряный",
        minHook = "14",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупного серебряного карася можно использовать №8–10"
    ),

    FishHookRecommendation(
        fishName = "Карп",
        minHook = "10",
        recommendedHook = "6",
        maxHook = "1",
        note = "Для трофейного карпа можно использовать №1/0–2/0"
    ),

    FishHookRecommendation(
        fishName = "Красноперка",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупной красноперки можно использовать №8–10"
    ),

    FishHookRecommendation(
        fishName = "Лещ",
        minHook = "14",
        recommendedHook = "10",
        maxHook = "6",
        note = "Для крупного леща можно использовать №4–6"
    ),

    FishHookRecommendation(
        fishName = "Линь",
        minHook = "12",
        recommendedHook = "10",
        maxHook = "6",
        note = "Для крупного линя можно использовать №4–6"
    ),

    FishHookRecommendation(
        fishName = "Налим",
        minHook = "8",
        recommendedHook = "4",
        maxHook = "1/0",
        note = "Для крупного налима можно использовать №2/0–4/0"
    ),

    FishHookRecommendation(
        fishName = "Нельма",
        minHook = "6",
        recommendedHook = "2",
        maxHook = "2/0",
        note = "Для крупной нельмы можно использовать №3/0–5/0"
    ),

    FishHookRecommendation(
        fishName = "Обыкновенный подкаменщик",
        minHook = "20",
        recommendedHook = "18",
        maxHook = "14",
        note = "Для подкаменщика предпочтительны небольшие крючки №16–20"
    ),

    FishHookRecommendation(
        fishName = "Осетр сибирский",
        minHook = "4",
        recommendedHook = "1/0",
        maxHook = "4/0",
        note = "Для крупного осетра используют усиленные крючки №5/0–8/0"
    ),

    FishHookRecommendation(
        fishName = "Окунь",
        minHook = "14",
        recommendedHook = "10",
        maxHook = "4",
        note = "Для крупного окуня можно использовать №2–4"
    ),

    FishHookRecommendation(
        fishName = "Плотва",
        minHook = "18",
        recommendedHook = "14",
        maxHook = "10",
        note = "Для крупной плотвы можно использовать №8–10"
    ),

    FishHookRecommendation(
        fishName = "Рипус",
        minHook = "16",
        recommendedHook = "14",
        maxHook = "10",
        note = "Для крупного рипуса можно использовать №8–10"
    ),

    FishHookRecommendation(
        fishName = "Рыбец",
        minHook = "14",
        recommendedHook = "10",
        maxHook = "6",
        note = "Для крупного рыбца можно использовать №4–6"
    ),

    FishHookRecommendation(
        fishName = "Сазан",
        minHook = "8",
        recommendedHook = "4",
        maxHook = "1/0",
        note = "Для трофейного сазана можно использовать №2/0–4/0"
    ),

    FishHookRecommendation(
        fishName = "Сиг",
        minHook = "14",
        recommendedHook = "10",
        maxHook = "6",
        note = "Для крупного сига можно использовать №4–6"
    ),

    FishHookRecommendation(
        fishName = "Сом",
        minHook = "4",
        recommendedHook = "1/0",
        maxHook = "5/0",
        note = "Для трофейного сома можно использовать №6/0–10/0"
    ),

    FishHookRecommendation(
        fishName = "Стерлядь",
        minHook = "6",
        recommendedHook = "2",
        maxHook = "1/0",
        note = "Для крупной стерляди используют усиленные крючки №2/0–4/0"
    ),

    FishHookRecommendation(
        fishName = "Судак",
        minHook = "8",
        recommendedHook = "4",
        maxHook = "1/0",
        note = "Для крупного судака можно использовать №2/0–3/0"
    ),

    FishHookRecommendation(
        fishName = "Таймень",
        minHook = "2",
        recommendedHook = "2/0",
        maxHook = "6/0",
        note = "Для трофейного тайменя используют мощные крючки №8/0–12/0"
    ),

    FishHookRecommendation(
        fishName = "Толстолобик",
        minHook = "8",
        recommendedHook = "4",
        maxHook = "1/0",
        note = "Для крупного толстолобика используют специальные усиленные крючки №2/0–4/0"
    ),

    FishHookRecommendation(
        fishName = "Форель",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "6",
        note = "Для крупной форели можно использовать №4–6"
    ),

    FishHookRecommendation(
        fishName = "Чехонь",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупной чехони можно использовать №6–8"
    ),

    FishHookRecommendation(
        fishName = "Хариус сибирский",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупного сибирского хариуса можно использовать №6–8"
    ),

    FishHookRecommendation(
        fishName = "Хариус европейский",
        minHook = "16",
        recommendedHook = "12",
        maxHook = "8",
        note = "Для крупного европейского хариуса можно использовать №6–8"
    ),

    FishHookRecommendation(
        fishName = "Щука",
        minHook = "4",
        recommendedHook = "1/0",
        maxHook = "5/0",
        note = "Для крупной щуки можно использовать №6/0–8/0"
    ),

    FishHookRecommendation(
        fishName = "Язь",
        minHook = "14",
        recommendedHook = "10",
        maxHook = "6",
        note = "Для крупного язя можно использовать №4–6"
    )

)
