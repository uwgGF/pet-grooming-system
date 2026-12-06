package com.pet.support;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Random;

/**
 * 验证码图片绘制
 *
 * 不引入第三方图形库，直接用 JDK 自带的 Java2D 画：底色、干扰线、噪点、
 * 逐字符随机旋转与轻微错位。目的是「人一眼能认、脚本不好自动切分」，
 * 不做成 OCR 训练集，也不做成看不清的迷宫。
 */
public final class CaptchaRenderer {

    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;

    /** 深色系字符，配合浅底才有足够对比度 */
    private static final Color[] INK = {
            new Color(0x2C3E50), new Color(0x1D6B57), new Color(0x7B3F00),
            new Color(0x3A3A8C), new Color(0x8C2F39)
    };

    private static final Random RANDOM = new Random();

    private CaptchaRenderer() {
    }

    /** 渲染成 PNG 字节数组 */
    public static byte[] png(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // 浅灰底，避免纯白在深色页面上刺眼
            g.setColor(new Color(0xF7F8FA));
            g.fillRect(0, 0, WIDTH, HEIGHT);

            // 干扰线：淡色，只增加切分难度，不遮挡字形
            for (int i = 0; i < 6; i++) {
                g.setColor(randomLight());
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT),
                        RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT));
            }

            // 噪点
            for (int i = 0; i < 90; i++) {
                g.setColor(randomLight());
                g.fillRect(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), 1, 1);
            }

            // 逐字符绘制：随机旋转 ±18°、上下浮动 3px
            int charWidth = (WIDTH - 16) / code.length();
            Font font = new Font("Arial", Font.BOLD, 26);
            g.setFont(font);
            for (int i = 0; i < code.length(); i++) {
                AffineTransform saved = g.getTransform();
                double angle = Math.toRadians(-18 + RANDOM.nextInt(37));
                int x = 10 + i * charWidth;
                int y = 29 + RANDOM.nextInt(7) - 3;
                g.rotate(angle, x + charWidth / 2.0, y - 8);
                g.setColor(INK[RANDOM.nextInt(INK.length)]);
                g.drawString(String.valueOf(code.charAt(i)), x, y);
                g.setTransform(saved);
            }

            // 一条贯穿的深色弧线，进一步打断垂直投影特征
            g.setColor(new Color(0xB0B7C3));
            g.setStroke(new BasicStroke(1.6f));
            g.drawArc(-10, RANDOM.nextInt(20) - 5, WIDTH + 20, HEIGHT, 0, 180);
        } finally {
            g.dispose();
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("验证码图片生成失败", e);
        }
    }

    /** data URL，前端可直接塞进 img.src，省一次请求 */
    public static String dataUrl(String code) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png(code));
    }

    private static Color randomLight() {
        int v = 150 + RANDOM.nextInt(90);
        return new Color(v, v, 150 + RANDOM.nextInt(90));
    }
}
