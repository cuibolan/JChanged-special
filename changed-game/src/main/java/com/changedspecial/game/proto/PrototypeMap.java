package com.changedspecial.game.proto;

/**
 * 占位原型地图：用字符网格描述可通行地板、墙体与事件格。
 *
 * <p>字符约定：{@code #} 墙体、{@code .} 地板、{@code P} 玩家起点、{@code E} 事件格。
 * 网格为 17×13，单格 32 逻辑像素，对应 VX 544×416 逻辑分辨率。
 */
public final class PrototypeMap {

    /** 单格边长（逻辑像素）。 */
    public static final int TILE_SIZE = 32;

    private static final String[] DEFAULT_ROWS = {
        "#################",
        "#.......#.......#",
        "#.......#.......#",
        "#...P...#...E...#",
        "#.......#.......#",
        "#.......#.......#",
        "#######.#####.###",
        "#.......#.......#",
        "#.......#.......#",
        "#...E...#.......#",
        "#.......#.......#",
        "#.......#.......#",
        "#################",
    };

    private final String[] rows;
    private final int cols;
    private final int startCol;
    private final int startRow;
    private final int eventCol;
    private final int eventRow;

    /**
     * 使用内置默认地图构造。
     */
    public PrototypeMap() {
        this(DEFAULT_ROWS);
    }

    /**
     * 显式字符网格构造，便于测试替换布局。
     *
     * @param rows 每行字符，宽度必须一致
     * @throws IllegalArgumentException 行宽不一致或缺少起点/事件格时抛出
     */
    public PrototypeMap(String[] rows) {
        this.rows = rows.clone();
        this.cols = rows[0].length();
        for (String row : rows) {
            if (row.length() != cols) {
                throw new IllegalArgumentException("map rows must share the same width");
            }
        }
        int[] start = locate('P');
        int[] event = locate('E');
        this.startCol = start[0];
        this.startRow = start[1];
        this.eventCol = event[0];
        this.eventRow = event[1];
    }

    /**
     * 默认地图实例。
     *
     * @return 内置占位地图
     */
    public static PrototypeMap defaultMap() {
        return new PrototypeMap(DEFAULT_ROWS);
    }

    /**
     * 目标格是否不可通行。
     *
     * @param col 列（从 0 开始）
     * @param row 行（从 0 开始）
     * @return 墙体或越界返回 {@code true}
     */
    public boolean blocked(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows.length) {
            return true;
        }
        return rows[row].charAt(col) == '#';
    }

    /**
     * 网格列数。
     *
     * @return 列数
     */
    public int cols() {
        return cols;
    }

    /**
     * 网格行数。
     *
     * @return 行数
     */
    public int rowCount() {
        return rows.length;
    }

    /**
     * 玩家起点列。
     *
     * @return 列索引
     */
    public int startCol() {
        return startCol;
    }

    /**
     * 玩家起点行。
     *
     * @return 行索引
     */
    public int startRow() {
        return startRow;
    }

    /**
     * 事件格列。
     *
     * @return 列索引
     */
    public int eventCol() {
        return eventCol;
    }

    /**
     * 事件格行。
     *
     * @return 行索引
     */
    public int eventRow() {
        return eventRow;
    }

    /**
     * 原始网格字符，供绘制层识别事件格。
     *
     * @param col 列索引
     * @param row 行索引
     * @return 字符；越界返回 {@code '#'}
     */
    public char charAt(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows.length) {
            return '#';
        }
        return rows[row].charAt(col);
    }

    private int[] locate(char marker) {
        for (int r = 0; r < rows.length; r++) {
            int c = rows[r].indexOf(marker);
            if (c >= 0) {
                return new int[]{c, r};
            }
        }
        throw new IllegalArgumentException("map is missing marker: " + marker);
    }
}
