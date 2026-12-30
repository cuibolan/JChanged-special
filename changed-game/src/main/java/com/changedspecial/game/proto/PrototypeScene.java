package com.changedspecial.game.proto;

import com.changedspecial.platform.Graphics;
import com.changedspecial.platform.Input;
import com.changedspecial.platform.InputKey;

/**
 * 占位原型场景：玩家四向移动、墙体碰撞、踩事件格弹出文本框。
 *
 * <p>纯逻辑与绘制分离：{@link #update(Input)} 只读取输入并改状态，
 * {@link #draw(Graphics)} 只按状态绘制；场景不依赖任何窗口库或素材。
 * 事件文本、色块均为占位，授权到位后替换为真实素材与剧情。
 */
public final class PrototypeScene {

    private static final int FLOOR_COLOR = 0xFF222B33;
    private static final int WALL_COLOR = 0xFF555560;
    private static final int EVENT_COLOR = 0xFF3F7A52;
    private static final int PLAYER_COLOR = 0xFFE6C25E;
    private static final int TEXTBOX_COLOR = 0xDD111118;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private static final String EVENT_TEXT = "Placeholder: you triggered an event.";
    private static final String PROMPT_TITLE = "Original assets not imported; running placeholder prototype.";
    private static final String PROMPT_HINT = "Pass --install-dir=<dir> to import from the Changed installation directory.";
    private static final int PROMPT_BANNER_COLOR = 0xDD1A222B;

    private final PrototypeMap map;
    private final boolean showImportPrompt;
    private int playerCol;
    private int playerRow;
    private boolean textboxOpen;
    private boolean eventTriggered;

    /**
     * 使用内置默认地图构造场景，不显示资源导入提示。
     */
    public PrototypeScene() {
        this(false);
    }

    /**
     * 显式指定地图构造场景。
     *
     * @param map 占位地图
     */
    public PrototypeScene(PrototypeMap map) {
        this(map, false);
    }

    /**
     * 显式指定地图与是否显示资源导入提示。
     *
     * @param map               占位地图
     * @param showImportPrompt  未导入资源时在画面顶部显示导入提示横幅
     */
    public PrototypeScene(PrototypeMap map, boolean showImportPrompt) {
        this.map = map;
        this.showImportPrompt = showImportPrompt;
        this.playerCol = map.startCol();
        this.playerRow = map.startRow();
    }

    /**
     * 使用内置默认地图并指定是否显示导入提示。
     *
     * @param showImportPrompt 未导入资源时显示导入提示横幅
     */
    public PrototypeScene(boolean showImportPrompt) {
        this(PrototypeMap.defaultMap(), showImportPrompt);
    }

    /**
     * 推进一帧：读取方向输入并做碰撞移动，判断事件触发；文本框打开时只响应确认键。
     *
     * @param input 平台输入
     */
    public void update(Input input) {
        if (textboxOpen) {
            if (input.isTriggered(InputKey.CONFIRM)) {
                textboxOpen = false;
            }
            return;
        }

        int dx = 0;
        int dy = 0;
        if (input.isDown(InputKey.UP)) {
            dy = -1;
        } else if (input.isDown(InputKey.DOWN)) {
            dy = 1;
        } else if (input.isDown(InputKey.LEFT)) {
            dx = -1;
        } else if (input.isDown(InputKey.RIGHT)) {
            dx = 1;
        }
        if (dx == 0 && dy == 0) {
            return;
        }

        int nextCol = playerCol + dx;
        int nextRow = playerRow + dy;
        if (!map.blocked(nextCol, nextRow)) {
            playerCol = nextCol;
            playerRow = nextRow;
        }

        if (!eventTriggered && playerCol == map.eventCol() && playerRow == map.eventRow()) {
            eventTriggered = true;
            textboxOpen = true;
        }
    }

    /**
     * 按当前状态绘制占位画面。
     *
     * @param graphics 平台图形接口
     */
    public void draw(Graphics graphics) {
        for (int r = 0; r < map.rowCount(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                char marker = map.charAt(c, r);
                int color = switch (marker) {
                    case '#' -> WALL_COLOR;
                    case 'E' -> EVENT_COLOR;
                    default -> FLOOR_COLOR;
                };
                graphics.fillRect(c * PrototypeMap.TILE_SIZE, r * PrototypeMap.TILE_SIZE,
                        PrototypeMap.TILE_SIZE, PrototypeMap.TILE_SIZE, color);
            }
        }

        graphics.fillRect(playerCol * PrototypeMap.TILE_SIZE + 4,
                playerRow * PrototypeMap.TILE_SIZE + 4,
                PrototypeMap.TILE_SIZE - 8, PrototypeMap.TILE_SIZE - 8, PLAYER_COLOR);

        if (showImportPrompt) {
            graphics.fillRect(16, 12, graphics.width() - 32, 56, PROMPT_BANNER_COLOR);
            graphics.drawText(PROMPT_TITLE, 28, 34, TEXT_COLOR);
            graphics.drawText(PROMPT_HINT, 28, 56, TEXT_COLOR);
        }

        if (textboxOpen) {
            int boxY = graphics.height() - 112;
            graphics.fillRect(16, boxY, graphics.width() - 32, 80, TEXTBOX_COLOR);
            graphics.drawText(EVENT_TEXT, 28, boxY + 46, TEXT_COLOR);
        }
    }

    /**
     * 玩家当前列，供测试断言。
     *
     * @return 列索引
     */
    public int playerCol() {
        return playerCol;
    }

    /**
     * 玩家当前行，供测试断言。
     *
     * @return 行索引
     */
    public int playerRow() {
        return playerRow;
    }

    /**
     * 文本框是否打开。
     *
     * @return 打开返回 {@code true}
     */
    public boolean textboxOpen() {
        return textboxOpen;
    }

    /**
     * 事件是否已触发过。
     *
     * @return 已触发返回 {@code true}
     */
    public boolean eventTriggered() {
        return eventTriggered;
    }

    /**
     * 是否显示资源导入提示横幅。
     *
     * @return 显示提示返回 {@code true}
     */
    public boolean showingImportPrompt() {
        return showImportPrompt;
    }

    /** 测试辅助：把玩家放到指定格，不经过碰撞校验。 */
    void placePlayer(int col, int row) {
        this.playerCol = col;
        this.playerRow = row;
    }
}
