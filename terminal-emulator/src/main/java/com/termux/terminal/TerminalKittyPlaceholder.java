package com.termux.terminal;

import java.util.Arrays;

/**
 * Reads the unicode placeholder cells of the kitty graphics protocol, which display the image of a
 * virtual placement, see {@link TerminalEmulator.KittyVirtualPlacement}.
 *
 * A placeholder cell is the {@link #PLACEHOLDER} character, with the lower 24 bits of the image id
 * encoded in its foreground color, either as a 24-bit color or as a 256 color index, followed by
 * up to three combining diacritics from {@link #DIACRITICS}, whose indexes are the row and the
 * column of the image cell that the placeholder displays, and the most significant byte of the
 * image id.
 *
 * Diacritics that are missing are inherited from the placeholder cell to the left, if it displays
 * the same image: if the row and the column are missing, then the row is the same and the column is
 * the next one, if only the column is missing and the row is the same, then the column is the next
 * one, and a missing most significant byte is the same. Otherwise, a missing row, column or most
 * significant byte is `0`.
 *
 * A reader is used for the cells of a row from left to right, and {@link #reset()} must be called
 * before a cell that does not directly follow the previous placeholder cell that was read, so that
 * the diacritics are only inherited from the cell to the left.
 *
 * - https://sw.kovidgoyal.net/kitty/graphics-protocol/#unicode-placeholders
 */
public final class TerminalKittyPlaceholder {

    /** The unicode placeholder character, from the supplementary private use area B. */
    public static final int PLACEHOLDER = 0x10EEEE;

    /**
     * The diacritics whose index in this array encode a row, a column or the most significant byte
     * of an image id, from `rowcolumn-diacritics.txt` of kitty. The array is sorted.
     */
    private static final int[] DIACRITICS = {
        0x0305, 0x030D, 0x030E, 0x0310, 0x0312, 0x033D, 0x033E, 0x033F,
        0x0346, 0x034A, 0x034B, 0x034C, 0x0350, 0x0351, 0x0352, 0x0357,
        0x035B, 0x0363, 0x0364, 0x0365, 0x0366, 0x0367, 0x0368, 0x0369,
        0x036A, 0x036B, 0x036C, 0x036D, 0x036E, 0x036F, 0x0483, 0x0484,
        0x0485, 0x0486, 0x0487, 0x0592, 0x0593, 0x0594, 0x0595, 0x0597,
        0x0598, 0x0599, 0x059C, 0x059D, 0x059E, 0x059F, 0x05A0, 0x05A1,
        0x05A8, 0x05A9, 0x05AB, 0x05AC, 0x05AF, 0x05C4, 0x0610, 0x0611,
        0x0612, 0x0613, 0x0614, 0x0615, 0x0616, 0x0617, 0x0657, 0x0658,
        0x0659, 0x065A, 0x065B, 0x065D, 0x065E, 0x06D6, 0x06D7, 0x06D8,
        0x06D9, 0x06DA, 0x06DB, 0x06DC, 0x06DF, 0x06E0, 0x06E1, 0x06E2,
        0x06E4, 0x06E7, 0x06E8, 0x06EB, 0x06EC, 0x0730, 0x0732, 0x0733,
        0x0735, 0x0736, 0x073A, 0x073D, 0x073F, 0x0740, 0x0741, 0x0743,
        0x0745, 0x0747, 0x0749, 0x074A, 0x07EB, 0x07EC, 0x07ED, 0x07EE,
        0x07EF, 0x07F0, 0x07F1, 0x07F3, 0x0816, 0x0817, 0x0818, 0x0819,
        0x081B, 0x081C, 0x081D, 0x081E, 0x081F, 0x0820, 0x0821, 0x0822,
        0x0823, 0x0825, 0x0826, 0x0827, 0x0829, 0x082A, 0x082B, 0x082C,
        0x082D, 0x0951, 0x0953, 0x0954, 0x0F82, 0x0F83, 0x0F86, 0x0F87,
        0x135D, 0x135E, 0x135F, 0x17DD, 0x193A, 0x1A17, 0x1A75, 0x1A76,
        0x1A77, 0x1A78, 0x1A79, 0x1A7A, 0x1A7B, 0x1A7C, 0x1B6B, 0x1B6D,
        0x1B6E, 0x1B6F, 0x1B70, 0x1B71, 0x1B72, 0x1B73, 0x1CD0, 0x1CD1,
        0x1CD2, 0x1CDA, 0x1CDB, 0x1CE0, 0x1DC0, 0x1DC1, 0x1DC3, 0x1DC4,
        0x1DC5, 0x1DC6, 0x1DC7, 0x1DC8, 0x1DC9, 0x1DCB, 0x1DCC, 0x1DD1,
        0x1DD2, 0x1DD3, 0x1DD4, 0x1DD5, 0x1DD6, 0x1DD7, 0x1DD8, 0x1DD9,
        0x1DDA, 0x1DDB, 0x1DDC, 0x1DDD, 0x1DDE, 0x1DDF, 0x1DE0, 0x1DE1,
        0x1DE2, 0x1DE3, 0x1DE4, 0x1DE5, 0x1DE6, 0x1DFE, 0x20D0, 0x20D1,
        0x20D4, 0x20D5, 0x20D6, 0x20D7, 0x20DB, 0x20DC, 0x20E1, 0x20E7,
        0x20E9, 0x20F0, 0x2CEF, 0x2CF0, 0x2CF1, 0x2DE0, 0x2DE1, 0x2DE2,
        0x2DE3, 0x2DE4, 0x2DE5, 0x2DE6, 0x2DE7, 0x2DE8, 0x2DE9, 0x2DEA,
        0x2DEB, 0x2DEC, 0x2DED, 0x2DEE, 0x2DEF, 0x2DF0, 0x2DF1, 0x2DF2,
        0x2DF3, 0x2DF4, 0x2DF5, 0x2DF6, 0x2DF7, 0x2DF8, 0x2DF9, 0x2DFA,
        0x2DFB, 0x2DFC, 0x2DFD, 0x2DFE, 0x2DFF, 0xA66F, 0xA67C, 0xA67D,
        0xA6F0, 0xA6F1, 0xA8E0, 0xA8E1, 0xA8E2, 0xA8E3, 0xA8E4, 0xA8E5,
        0xA8E6, 0xA8E7, 0xA8E8, 0xA8E9, 0xA8EA, 0xA8EB, 0xA8EC, 0xA8ED,
        0xA8EE, 0xA8EF, 0xA8F0, 0xA8F1, 0xAAB0, 0xAAB2, 0xAAB3, 0xAAB7,
        0xAAB8, 0xAABE, 0xAABF, 0xAAC1, 0xFE20, 0xFE21, 0xFE22, 0xFE23,
        0xFE24, 0xFE25, 0xFE26, 0x10A0F, 0x10A38, 0x1D185, 0x1D186, 0x1D187,
        0x1D188, 0x1D189, 0x1D1AA, 0x1D1AB, 0x1D1AC, 0x1D1AD, 0x1D242, 0x1D243,
        0x1D244,
    };

    private boolean mValid = false;
    private int mLowImageId;
    private int mImageIdMsb;
    private int mRow;
    private int mColumn;

    /** The image id of the last placeholder cell read. */
    public int getImageId() {
        return (mImageIdMsb << 24) | mLowImageId;
    }

    /** The 0-based row of the image cell that the last placeholder cell read displays. */
    public int getRow() {
        return mRow;
    }

    /** The 0-based column of the image cell that the last placeholder cell read displays. */
    public int getColumn() {
        return mColumn;
    }

    /** Forget the last placeholder cell read, so that the next cell does not inherit from it. */
    public void reset() {
        mValid = false;
    }

    /**
     * Read the cell at an index of the text of a row, if it is a placeholder cell.
     *
     * @param text The text of the row.
     * @param index The index of the first char of the cell.
     * @param textEnd The index after the last char used in the text.
     * @param foreColor The foreground color of the cell, as returned by
     *                  {@link TextStyle#decodeForeColor(long)}.
     * @return Returns the index after the chars of the cell, including its combining characters,
     * if it is a placeholder cell, otherwise `-1`, in which case the reader is reset.
     */
    public int readCell(char[] text, int index, int textEnd, int foreColor) {
        if (index + 1 >= textEnd || !Character.isHighSurrogate(text[index]) ||
            Character.toCodePoint(text[index], text[index + 1]) != PLACEHOLDER) {
            mValid = false;
            return -1;
        }

        int row = -1;
        int column = -1;
        int imageIdMsb = -1;
        int diacriticsCount = 0;

        int i = index + 2;
        while (i < textEnd) {
            final char c = text[i];
            final boolean isSurrogatePair = Character.isHighSurrogate(c) && i + 1 < textEnd;
            final int codePoint = isSurrogatePair ? Character.toCodePoint(c, text[i + 1]) : c;
            if (WcWidth.width(codePoint) > 0) break;
            i += isSurrogatePair ? 2 : 1;

            final int value = getDiacriticIndex(codePoint);
            if (value < 0) continue;
            if (diacriticsCount == 0) row = value;
            else if (diacriticsCount == 1) column = value;
            else if (diacriticsCount == 2) imageIdMsb = value & 0xff;
            diacriticsCount++;
        }

        final int lowImageId = getImageIdFromForeColor(foreColor);
        final boolean continuesPrevious = mValid && mLowImageId == lowImageId;

        if (row < 0) {
            if (continuesPrevious) {
                row = mRow;
                column = mColumn + 1;
            } else {
                row = 0;
                column = 0;
            }
        } else if (column < 0) {
            column = (continuesPrevious && mRow == row) ? mColumn + 1 : 0;
        }

        if (imageIdMsb < 0) {
            imageIdMsb = (continuesPrevious && mRow == row && mColumn + 1 == column) ? mImageIdMsb : 0;
        }

        mValid = true;
        mLowImageId = lowImageId;
        mImageIdMsb = imageIdMsb;
        mRow = row;
        mColumn = column;
        return i;
    }

    /** Get the value that a diacritic encodes, or `-1` if it is not one of the {@link #DIACRITICS}. */
    public static int getDiacriticIndex(int codePoint) {
        int index = Arrays.binarySearch(DIACRITICS, codePoint);
        return index >= 0 ? index : -1;
    }

    /** Get the diacritic that encodes a value, or `-1` if the value cannot be encoded. */
    public static int getDiacritic(int value) {
        return (value >= 0 && value < DIACRITICS.length) ? DIACRITICS[value] : -1;
    }

    /**
     * Get the lower 24 bits of the image id encoded in the foreground color of a placeholder cell,
     * which is the 24-bit color, or the 256 color index. The default foreground color encodes `0`,
     * which is not a valid image id.
     */
    public static int getImageIdFromForeColor(int foreColor) {
        if ((foreColor & 0xff000000) == 0xff000000) return foreColor & 0x00ffffff;
        if (foreColor >= 0 && foreColor < 256) return foreColor;
        return 0;
    }

}
