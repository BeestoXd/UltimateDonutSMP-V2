package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AllCapsPlayerNameTest {

    @Test
    void baltopDialogRowPreservesAllCapsPlayerNames() {
        String row = " &fMC_PRO30 &8\u2014 &#00FC00$ &f904";
        String plain = PlainTextComponentSerializer.plainText().serialize(DialogText.of(row, null));
        assertEquals(" MC_PRO30 \u2014 $ 904", plain);

        String withCompactValue = " &fMC_NOOB30 &8\u2014 &#00FC00$ &f1K";
        assertEquals(" MC_NOOB30 \u2014 $ 1K",
                PlainTextComponentSerializer.plainText().serialize(DialogText.of(withCompactValue, null)));

        String pureAlphaName = " &fDREAM &8\u2014 &#00FC00$ &f5M";
        assertEquals(" DREAM \u2014 $ 5M",
                PlainTextComponentSerializer.plainText().serialize(DialogText.of(pureAlphaName, null)));
    }

    @Test
    void preserveCaseProtectsMultiWordAllCapsNamesInsideAllCapsSentences() {
        String line = "&cWINNER: &f" + ColorUtils.preserveCase(".PRO GAMER") + " &cWON THE EVENT";
        assertEquals("\u00A7cWinner: \u00A7f.PRO GAMER \u00A7cWon The Event", ColorUtils.colorize(line));
    }

    @Test
    void identifierWordsStayIntactInsideAllCapsMessages() {
        assertEquals("\u00A7cPlayer \u00A7fMC_PRO30 \u00A7cJoined",
                ColorUtils.colorize("&cPLAYER &fMC_PRO30 &cJOINED"));
        assertEquals("\u00A7bMC_PRO30", ColorUtils.colorize("&bMC_PRO30"));
        assertEquals("\u00A7bNOTCH", ColorUtils.colorize("&bNOTCH"));
    }
}
