package com.OTCHIM.otchim_science.journal;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.api.JournalAPI;
import net.minecraft.resources.ResourceLocation;

/**
 * Built-in Research Journal entries (2.5.0). Registered once at mod setup via
 * {@link JournalAPI#registerEntry}. Other mods / code can add more entries through
 * the same API.
 */
public final class JournalBuiltinEntries {
    public static final ResourceLocation WELCOME = id("first_page");
    public static final ResourceLocation SYLVARIUM = id("sylvarium");
    public static final ResourceLocation CHAOSIUM = id("chaosium");
    public static final ResourceLocation GRAVITONIUM = id("gravitonium");

    private static boolean registered = false;

    private JournalBuiltinEntries() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, path);
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        JournalAPI.registerEntry(WELCOME, "Первая страница",
                """
                # Первая страница

                Это мой **исследовательский журнал**. Сюда я записываю всё, что узнаю о мане, металлах и странностях этого мира.

                [color=#7A2E1D]Осторожно:[/color] опыты с [color=#5A2C8A]хаосием[/color] могут стоить мне лет жизни!

                ![Кристалл маны](otchim_science:gui/journal/illustration_mana.png)

                - Изучай руды и биомы
                - Записывай рецепты
                - Не забывай про *хроно-частицы*

                > «Знание — тоже ресурс.»
                """);

        JournalAPI.registerEntry(SYLVARIUM, "Сильварий и мана",
                """
                ## Сильварий и мана

                **Сильварий** — мягкий металл, который проводит ману. Из него делают провода и трубы для машин.

                Ману можно накопить в *кристалле маны* или в [color=#1F6FA8]аккумуляторе[/color]. Наполнитель насыщает предметы маной, но сильно греется — ставь рядом охлаждающие модули!

                ![Провод из сильвария](otchim_science:gui/journal/illustration_sylvarium.png)

                ---

                `Провод` соединяет источники маны с приёмниками.
                """);

        JournalAPI.registerEntry(CHAOSIUM, "Осколок хаосия",
                """
                ## Осколок хаосия

                [color=#8B1A1A]Элемент Судного Дня.[/color] Излучает хроно-частицы и старит вещи в инвентаре. Если носить больше четырёх осколков — жди беды.

                Осколок можно насыщать маной в эфирном наполнителе. При **10000Ф** он раскалывается и останавливает время вокруг.

                ![Осколок хаосия](otchim_science:gui/journal/illustration_chaosium.png)
                """);

        JournalAPI.registerEntry(GRAVITONIUM, "Гравитоний",
                """
                ## Гравитоний

                Очень тяжёлый металл. Блок гравитония падает вниз и давит всё на своём пути, а ботинки из него гасят отбрасывание и поднимают ударную волну при падении.

                - Блок гравитония
                - Стержень гравитония
                - Гравитониевые ботинки

                ![Гравитоний](otchim_science:gui/journal/illustration_gravitonium.png)
                """);
    }
}
