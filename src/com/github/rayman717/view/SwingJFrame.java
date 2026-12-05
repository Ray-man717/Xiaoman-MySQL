package com.github.rayman717.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 旧版 Swing 登录界面（已弃用，现用 JavaFX）。
 *
 * <p>保留原因：早期版本用它做登录页，现在界面已迁到 JavaFXMain，
 * 本类仅供对照，不要在新代码里使用。
 *
 * <p>Swing 的布局方式：窗口用 BorderLayout 分北/中/南，
 * 内部的定位主要靠 setBounds（绝对坐标），改分辨率时容易错位。
 */
public class SwingJFrame extends JFrame {
    /** 构造（已弃用）：搭一个带标题和登录按钮的窗口。 */
    @Deprecated
    public SwingJFrame(String title) {
        // 窗口标题
        setTitle(title);
        // 取内容面板
        Container container = getContentPane();
        // 窗口位置和大小（x, y, 宽, 高）
        setBounds(200, 200, 600, 500); // 稍微改扁一点
        // 白色背景
        container.setBackground(Color.WHITE);
        // 边界布局
        container.setLayout(new BorderLayout());

        // 1. 顶部标题
        // JLabel 默认居中，SwingConstants.CENTER 再显式指定一次
        JLabel label = new JLabel("欢迎使用 HMS 监测系统", SwingConstants.CENTER);
        // 字体：微软雅黑、加粗、20 号
        label.setFont(new Font("微软雅黑", Font.BOLD, 20));
        // 上下各留 20px 空白
        label.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        // 放到窗口顶部
        container.add(label, BorderLayout.NORTH);

        // 2. 底部登录按钮
        JPanel btnPanel = new JPanel(); // 用一个面板把按钮包起来，防止它被拉伸
        // 面板背景白色
        btnPanel.setBackground(Color.WHITE);

        // 登录按钮
        // 点击后创建一个模态登录框；注意这里没有真正校验账号密码
        JButton logIn = new JButton("点击登录");
        // 按钮字体：微软雅黑、常规、16 号
        logIn.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        // 点击事件：弹出登录框
        logIn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                // 弹出登录框
                SignIn text = new SignIn(SwingJFrame.this, "系统登录");
                // 显示为模态对话框
                text.setVisible(true);
            }
        });
        // 按钮放到面板里
        btnPanel.add(logIn);
        // 面板整体放到窗口底部；BorderLayout.SOUTH 会自动水平居中
        container.add(btnPanel, BorderLayout.SOUTH); // 放在底部，自动居中

        // 显示窗口
        setVisible(true);
        // 点右上角关闭时结束进程
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }
}

/** 登录对话框（旧版，已弃用）。 */
class SignIn extends JDialog {
    /** 构造（已弃用）：搭一个含用户提示、密码框和确认按钮的登录框。 */
    @Deprecated
    public SignIn(SwingJFrame frame, String title) {
        // 模态对话框：打开时父窗口不可操作
        super(frame, title, true);
        // 内容面板
        Container container = getContentPane();
        // 边界布局
        container.setLayout(new BorderLayout());

        // 设置弹窗大小，并用 setLocationRelativeTo 让它绝对居中于主窗口
        setSize(400, 500);
        setLocationRelativeTo(frame);

        // 1. 提示文字
        // 注意：Swing 里 JDialog 默认不是绝对布局，这里的 setBounds 依赖容器布局
        JLabel signUser = new JLabel("用户:", SwingConstants.CENTER);
        // 字体：微软雅黑、常规、14 号
        signUser.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        // 手动定位（绝对布局）
        signUser.setBounds(50,20,100,10);
        container.add(signUser);

        // 2. 密码输入框
        JPasswordField pwdField = new JPasswordField();
        // 手动定位和尺寸
        pwdField.setBounds(50, 50, 200, 30);
        // 用流式布局的面板包一层
        JPanel pwdPanel = new JPanel(new FlowLayout());
        // 面板白色
        pwdPanel.setBackground(Color.WHITE);
        // 首选尺寸
        pwdField.setPreferredSize(new Dimension(200, 30));
        // 输入框放进面板
        pwdPanel.add(pwdField);
        // 面板放到对话框中间
        container.add(pwdPanel, BorderLayout.CENTER);

        // 3. 确认按钮
        JButton confirmBtn = new JButton("确认");
        // 点击确认：取出密码并打印
        confirmBtn.addActionListener(e -> {
            // 从密码框取字符数组，再转字符串（getPassword 返回 char[]）
            String pwd = new String(pwdField.getPassword());
            System.out.println("你输入的密码是: " + pwd);
            dispose(); // 关闭弹窗
        });
        // 按钮面板
        JPanel btnPanel = new JPanel();
        // 面板白色
        btnPanel.setBackground(Color.WHITE);
        // 按钮加入面板
        btnPanel.add(confirmBtn);
        // 面板放底部
        container.add(btnPanel, BorderLayout.SOUTH);

        // 内容面板背景白色
        container.setBackground(Color.WHITE);
    }
}
