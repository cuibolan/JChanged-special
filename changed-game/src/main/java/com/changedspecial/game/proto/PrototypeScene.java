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

    private static final String EVENT_TEXT = "占位文本：你触发了一个事件。";

    private final PrototypeMap map;
    private int playerCol;
    private int playerRow;
    private boolean textboxOpen;
    private boolean eventTriggered;

    /**
     * 使用内置默认地图构造场景。
     */
    public PrototypeScene() {
        this(PrototypeMap.defaultMap());
    }

    /**
     * 显式指定地图构造场景。
     *
     * @param map 占位地图
     */
    public PrototypeScene(PrototypeMap map) {
        this.map = map;
        this.playerCol = map.startCol();
        this.playerRow = map.startRow();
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

    /** 测试辅助：把玩家放到指定格，不经过碰撞校验。 */
    void placePlayer(int col, int row) {
        this.playerCol = col;
        this.playerRow = row;
    }
}
