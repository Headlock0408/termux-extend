package com.termux.terminal;

/**
 * Tests the reading of the kitty graphics protocol unicode placeholder cells by
 * {@link TerminalKittyPlaceholder}, from the cells written to the terminal.
 *
 * - https://sw.kovidgoyal.net/kitty/graphics-protocol/#unicode-placeholders
 */
public class KittyPlaceholderTest extends TerminalTestCase {

    /** A placeholder character followed by the diacritics that encode the values passed. */
    private static String placeholder(int... values) {
        StringBuilder builder = new StringBuilder();
        builder.appendCodePoint(TerminalKittyPlaceholder.PLACEHOLDER);
        for (int value : values) builder.appendCodePoint(TerminalKittyPlaceholder.getDiacritic(value));
        return builder.toString();
    }

    /**
     * Read the first cells of a row, and return the image id, row and column of each placeholder
     * cell, or {@code null} for a cell that is not a placeholder.
     */
    private int[][] readCells(int row, int count) {
        TerminalBuffer screen = mTerminal.getScreen();
        TerminalRow line = screen.allocateFullLineIfNecessary(screen.externalToInternalRow(row));
        TerminalKittyPlaceholder reader = new TerminalKittyPlaceholder();

        int[][] cells = new int[count][];
        int index = line.findStartOfColumn(0);
        for (int column = 0; column < count; column++) {
            int foreColor = TextStyle.decodeForeColor(line.getStyle(column));
            int nextIndex = reader.readCell(line.mText, index, line.getSpaceUsed(), foreColor);
            if (nextIndex < 0) {
                index = line.findStartOfColumn(column + 1);
            } else {
                cells[column] = new int[]{reader.getImageId(), reader.getRow(), reader.getColumn()};
                index = nextIndex;
            }
        }
        return cells;
    }

    private static void assertCell(int[] cell, int imageId, int row, int column) {
        assertNotNull("not a placeholder cell", cell);
        assertEquals("image id", imageId, cell[0]);
        assertEquals("row", row, cell[1]);
        assertEquals("column", column, cell[2]);
    }

    public void testDiacriticTable() {
        assertEquals(0x0305, TerminalKittyPlaceholder.getDiacritic(0));
        assertEquals(0x030D, TerminalKittyPlaceholder.getDiacritic(1));
        assertEquals(0x1D244, TerminalKittyPlaceholder.getDiacritic(296));
        assertEquals(-1, TerminalKittyPlaceholder.getDiacritic(297));
        assertEquals(296, TerminalKittyPlaceholder.getDiacriticIndex(0x1D244));
        assertEquals(-1, TerminalKittyPlaceholder.getDiacriticIndex('a'));

        // The diacritics must be zero width so that they are stored in the cell of the placeholder.
        for (int value = 0; value < 297; value++) {
            assertEquals(0, WcWidth.width(TerminalKittyPlaceholder.getDiacritic(value)));
        }
        assertEquals(1, WcWidth.width(TerminalKittyPlaceholder.PLACEHOLDER));
    }

    public void testExplicitRowAndColumn() {
        // As ranger prints them: the image id in a 24-bit foreground color, and every cell with
        // both the row and the column diacritics.
        withTerminalSized(4, 3).enterString("\033[38;2;0;0;7m" +
            placeholder(2, 0) + placeholder(2, 1) + placeholder(2, 2) + "\033[39mx");
        int[][] cells = readCells(0, 4);
        assertCell(cells[0], 7, 2, 0);
        assertCell(cells[1], 7, 2, 1);
        assertCell(cells[2], 7, 2, 2);
        assertNull(cells[3]);
    }

    public void testInheritedRowAndColumn() {
        withTerminalSized(6, 2).enterString("\033[38;2;1;2;3m" +
            placeholder(4, 5) + placeholder() + placeholder() +
            placeholder(1) + placeholder() + placeholder(3));
        int imageId = (1 << 16) | (2 << 8) | 3;
        int[][] cells = readCells(0, 6);
        assertCell(cells[0], imageId, 4, 5);
        assertCell(cells[1], imageId, 4, 6);
        assertCell(cells[2], imageId, 4, 7);
        // Only the row, which differs from the cell to the left, so the column starts at 0.
        assertCell(cells[3], imageId, 1, 0);
        assertCell(cells[4], imageId, 1, 1);
        // Only the row, which differs again.
        assertCell(cells[5], imageId, 3, 0);
    }

    public void testNoDiacriticsAtStart() {
        withTerminalSized(3, 2).enterString("\033[38;5;42m" + placeholder() + placeholder());
        int[][] cells = readCells(0, 3);
        assertCell(cells[0], 42, 0, 0);
        assertCell(cells[1], 42, 0, 1);
        assertNull(cells[2]);
    }

    public void testImageIdMostSignificantByte() {
        withTerminalSized(3, 2).enterString("\033[38;5;42m" + placeholder(0, 0, 3) + placeholder() + placeholder(0, 2));
        int imageId = (3 << 24) | 42;
        int[][] cells = readCells(0, 3);
        assertCell(cells[0], imageId, 0, 0);
        assertCell(cells[1], imageId, 0, 1);
        // The byte is inherited when the cell continues the cell to the left.
        assertCell(cells[2], imageId, 0, 2);
    }

    public void testDifferentImageDoesNotInherit() {
        withTerminalSized(2, 2).enterString("\033[38;5;5m" + placeholder(3, 4) + "\033[38;5;6m" + placeholder());
        int[][] cells = readCells(0, 2);
        assertCell(cells[0], 5, 3, 4);
        assertCell(cells[1], 6, 0, 0);
    }

    public void testDefaultForegroundIsNoImage() {
        withTerminalSized(2, 2).enterString(placeholder(0, 0));
        int[][] cells = readCells(0, 1);
        assertCell(cells[0], 0, 0, 0);
    }

}
