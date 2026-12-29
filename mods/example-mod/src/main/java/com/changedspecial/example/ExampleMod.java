package com.changedspecial.example;

import com.changedspecial.api.Mod;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModLogger;
import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.Subscription;
import com.changedspecial.api.event.GameTickEvent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 示例模组入口：演示模组能拿到哪些能力，以及不能拿到哪些能力。
 *
 * <p>这个类只依赖 {@code changed-api}：没有加减速循环、没有直接绘制、没有文件系统路径，
 * 一切能力都从 {@link ModContext} 取。示例刻意保持“无素材、无游戏内容”，
 * 只做三件事：写日志、订阅 tick、读取自己包内的一个占位资源。
 */
@Mod(id = "example-mod")
public final class ExampleMod implements ModEntrypoint {

    /** 示例资源路径，位于本模组包的 {@code assets/} 目录下。 */
    public static final String GREETING_RESOURCE = "assets/greeting.txt";

    private Subscription tickSubscription;
    private ModLogger logger = ModLogger.noop();

    @Override
    public void onLoad(ModContext context) {
        logger = context.logger();
        logger.info("example mod loaded, apiVersion=" + context.metadata().apiVersion());

        ResourceLocation greeting = new ResourceLocation(context.metadata().id(), GREETING_RESOURCE);
        if (context.resources().exists(greeting)) {
            try (InputStream stream = context.resources().open(greeting);
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                context.logger().info("placeholder resource says: " + line);
            } catch (IOException e) {
                context.logger().error("cannot read placeholder resource", e);
            }
        } else {
            context.logger().warn("placeholder resource missing: " + greeting);
        }

        tickSubscription = context.events().subscribe(GameTickEvent.class, this::onTick);
    }

    private void onTick(GameTickEvent event) {
        if (event.tick() % 60 == 0) {
            // 只在整秒打点，避免刷屏；真实模组应自己做节流。
            logger.debug("heartbeat at tick " + event.tick());
        }
    }

    @Override
    public void onUnload(ModContext context) {
        if (tickSubscription != null) {
            tickSubscription.close();
            tickSubscription = null;
        }
        logger.info("example mod unloaded");
    }
}
