
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import javax.swing.table.*;
import java.util.regex.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class GUI extends JFrame {

    private static final Color NAVY = new Color(13, 35, 63);
    private static final Color RED = new Color(193, 28, 46);
    private static final Color INK = new Color(25, 40, 58);
    private static final Color MUTED = new Color(94, 109, 126);
    private static final Color PALE = new Color(242, 245, 248);
    private static final Color LINE = new Color(220, 226, 233);

    private static final String DEMO =
            "UNOFFICIAL STUDENT DEMO • NOT THE LIVE SCHOOL WEBSITE";

    private final JLayeredPane layers = new JLayeredPane();

    private JPanel chat, messages;
    private JScrollPane pageScroll, messageScroll;
    private JTextField input;
    private JButton send, launcher;
    private JLabel status;
    private JPanel typing;

    private boolean open = false;
    private boolean busy = false;

    public GUI() {

        super("BMHS Computer Science | SenatorAI-CS");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(700, 540));
        setLocationRelativeTo(null);
        setContentPane(layers);

        layers.setOpaque(true);
        layers.setBackground(Color.WHITE);


        JComponent page = buildPage();

        pageScroll = new JScrollPane(
                page,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        pageScroll.setBorder(null);
        pageScroll.getVerticalScrollBar().setUnitIncrement(22);

        layers.add(pageScroll, JLayeredPane.DEFAULT_LAYER);

        // Create floating AI chat
        chat = buildChat();
        layers.add(chat, JLayeredPane.PALETTE_LAYER);

        // Button to reopen minimized chat
        launcher = button(
                "✦ Ask SenatorAI-CS", NAVY, Color.WHITE
        );

        launcher.setFont(font(Font.BOLD, 15));
        launcher.setBorder(new EmptyBorder(10, 18, 10, 18));

        launcher.addActionListener(e -> {
            open = true;
            arrange();
            input.requestFocusInWindow();
        });

        layers.add(launcher, JLayeredPane.PALETTE_LAYER);

        // Unofficial demonstration label
        JLabel demo = label(DEMO, 10, Font.BOLD, NAVY);

        demo.setOpaque(true);
        demo.setBackground(new Color(255, 241, 201));
        demo.setHorizontalAlignment(SwingConstants.CENTER);
        demo.setBorder(new EmptyBorder(3, 8, 3, 8));

        layers.add(demo, JLayeredPane.MODAL_LAYER);

        // Responsive layout
        layers.addComponentListener(new ComponentAdapter() {

            @Override
            public void componentResized(ComponentEvent e) {
                arrange();
                demo.setBounds(0, 0, layers.getWidth(), 23);
            }
        });

        arrange();
    }

    // Position the website and floating chatbot
    private void arrange() {

        int w = layers.getWidth();
        int h = layers.getHeight();

        pageScroll.setBounds(
                0, 23, w, Math.max(0, h - 23)
        );

        int cw = Math.min(480, Math.max(1, w - 30));
        int ch = Math.min(690, Math.max(1, h - 67));

        chat.setBounds(
                w - cw - 22,
                h - ch - 22,
                cw,
                ch
        );

        chat.setVisible(open);

        launcher.setBounds(
                w - 232,
                h - 70,
                210,
                48
        );

        launcher.setVisible(!open);

        layers.revalidate();
        layers.repaint();
    }

    // UI helper methods
    private static Font font(int style, int size) {
        return new Font("SansSerif", style, size);
    }

    private static JLabel label(
            String text, int size, int style, Color color) {

        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);

        return l;
    }

    private static JPanel panel(
            LayoutManager layout, Color color) {

        JPanel p = new JPanel(layout);
        p.setBackground(color);

        return p;
    }

    private static JPanel vertical(Color color) {

        JPanel p = new JPanel();

        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(color);

        return p;
    }

    private static void height(JComponent c, int h) {

        c.setPreferredSize(new Dimension(1000, h));
        c.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, h)
        );
    }

    private static JLabel nav(
            String text, Color color, int size) {

        JLabel l = label(text, size, Font.BOLD, color);
        l.setBorder(new EmptyBorder(0, 9, 0, 9));

        return l;
    }

    // Custom rounded buttons
    private static JButton button(
            String text, Color bg, Color fg) {

        JButton b = new JButton(text);

        b.setFont(font(Font.BOLD, 13));
        b.setForeground(fg);
        b.setBackground(bg);
        b.setOpaque(true);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 12, 8, 12));

        b.setUI(new javax.swing.plaf.basic.BasicButtonUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                Graphics2D q = (Graphics2D) g.create();

                q.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                Color fill;

                if (!b.isEnabled()) {
                    fill = new Color(142, 151, 164);
                } else if (b.getModel().isPressed()) {
                    fill = bg.darker();
                } else if (b.getModel().isRollover()) {
                    fill = bg.brighter();
                } else {
                    fill = bg;
                }

                q.setColor(fill);

                q.fillRoundRect(
                        0, 0,
                        c.getWidth(),
                        c.getHeight(),
                        14, 14
                );

                q.dispose();

                super.paint(g, c);
            }
        });

        b.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        return b;
    }

    // Load optional image files
    private static BufferedImage load(String name) {

        try {
            return ImageIO.read(new File(name));
        } catch (Exception e) {
            return null;
        }
    }

    // Reconstructed BMHS homepage
    private JPanel buildPage() {
        JPanel page = vertical(Color.WHITE);
        page.setBorder(new EmptyBorder(24, 24, 24, 24));
        JPanel hero = vertical(NAVY);
        hero.setAlignmentX(0);
        hero.setBorder(new EmptyBorder(24,24,24,24));
        hero.add(label("BRIEN McMAHON HIGH SCHOOL  /  COMPUTER SCIENCE", 14, Font.BOLD, Color.WHITE));
        hero.add(Box.createVerticalStrut(10));
        hero.add(label("Find your path in computer science.", 28, Font.BOLD, Color.WHITE));
        hero.add(label("Ms. Medina  •  Course planning and programming support", 15, Font.PLAIN, Color.WHITE));
        hero.add(Box.createVerticalStrut(12));
        JButton start = button("Ask SenatorAI-CS", RED, Color.WHITE);
        start.setAlignmentX(0); start.addActionListener(e -> { open=true; arrange(); input.requestFocusInWindow(); });
        hero.add(start); hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,180)); page.add(hero);
        page.add(Box.createVerticalStrut(24));
        section(page, "Explore the courses");
        JPanel cards = panel(new GridLayout(2,2,10,10), Color.WHITE);
        cards.setAlignmentX(0); cards.setMaximumSize(new Dimension(Integer.MAX_VALUE,155));
        String[][] courses = {{"CS 1","Half-year introduction to computing"},{"Intro to AI","Half-year introduction to artificial intelligence"},{"AP Computer Science A","Java and problem solving"},{"IB Computer Science","Two-year HL and SL pathways"}};
        for (String[] course : courses) {
            JPanel card = vertical(PALE); card.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(10,12,10,12)));
            card.add(label(course[0],16,Font.BOLD,NAVY)); card.add(Box.createVerticalStrut(5)); card.add(label(course[1],12,Font.PLAIN,MUTED)); cards.add(card);
        }
        page.add(cards); page.add(Box.createVerticalStrut(24));
        section(page, "Course pathways");
        String[] headings = {"Grade 9", "Grade 10", "Grade 11", "Grade 12"};
        String[][] pathways = {
            {"CS 1 + Intro to AI", "AP CS A", "IB CS HL Year 1", "IB CS HL Year 2"},
            {"—", "CS 1 + Intro to AI", "IB CS HL Year 1", "IB CS HL Year 2"},
            {"—", "AP CS A", "IB CS HL Year 1", "IB CS HL Year 2"},
            {"—", "—", "CS 1 + Intro to AI", "AP CS A"},
            {"—", "—", "IB CS SL Year 1", "IB CS SL Year 2"},
            {"—", "—", "—", "CS 1 + Intro to AI"},
            {"—", "—", "—", "AP CS A"}
        };
        JTable table = new JTable(pathways, headings) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table.setRowHeight(40); table.setFont(font(Font.PLAIN,13)); table.getTableHeader().setFont(font(Font.BOLD,13));
        table.getTableHeader().setReorderingAllowed(false); table.setGridColor(LINE); table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col) {
                super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                String text=String.valueOf(value); setHorizontalAlignment(CENTER);
                if(!selected) {setForeground(NAVY);setBackground(text.startsWith("CS 1")?new Color(231,240,252):text.startsWith("AP")?new Color(255,240,213):text.startsWith("IB")?new Color(228,242,234):Color.WHITE);}
                return this;
            }
        });
        TableRowSorter<javax.swing.table.TableModel> sorter = new TableRowSorter<>(table.getModel());
        table.setRowSorter(sorter); for(int col=0;col<4;col++) sorter.setSortable(col,false);
        JPanel filter = panel(new FlowLayout(FlowLayout.LEFT,6,0),Color.WHITE); filter.setAlignmentX(0); filter.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
        filter.add(label("Starting grade:",13,Font.BOLD,NAVY));
        JComboBox<String> grades = new JComboBox<>(new String[]{"All pathways","Grade 9","Grade 10","Grade 11","Grade 12"});
        grades.addActionListener(e -> { int grade=grades.getSelectedIndex(); sorter.setRowFilter(grade==0?null:new RowFilter<javax.swing.table.TableModel,Integer>() { public boolean include(Entry<? extends javax.swing.table.TableModel,? extends Integer> entry) { int row=entry.getIdentifier(); return (row==0?1:row<=2?2:row<=4?3:4)==grade; }}); });
        filter.add(grades);page.add(filter);page.add(Box.createVerticalStrut(8));
        JScrollPane pane = new JScrollPane(table);
        pane.setAlignmentX(0);
        pane.setPreferredSize(new Dimension(700, 310));
        pane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 310));
        page.add(pane);
        page.add(Box.createVerticalStrut(12));
        JTextArea notes = new JTextArea("CS 1 and Intro to AI are each half-year courses. Confirm actual placement and prerequisites with Ms. Medina. Example assignments, dates and policies are fictional. The browser version also includes the original chart photograph and grade filters.");
        notes.setEditable(false); notes.setLineWrap(true); notes.setWrapStyleWord(true);
        notes.setFont(font(Font.PLAIN,14)); notes.setBackground(Color.WHITE);
        notes.setAlignmentX(0); notes.setMaximumSize(new Dimension(Integer.MAX_VALUE,90));
        page.add(notes);
        return page;
    }

    // Section headings
    private static void section(JPanel p, String title) {

        JLabel heading = label(
                title, 29, Font.BOLD, NAVY
        );

        heading.setAlignmentX(0);
        p.add(heading);

        JPanel accent = panel(null, RED);

        accent.setAlignmentX(0);

        accent.setMaximumSize(new Dimension(49, 4));
        accent.setPreferredSize(new Dimension(49, 4));

        p.add(Box.createVerticalStrut(7));
        p.add(accent);
        p.add(Box.createVerticalStrut(9));
    }

    // Individual news entries
    private static JPanel newsRow(
            String date, String text) {

        JPanel p = vertical(Color.WHITE);

        p.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, LINE),
                new EmptyBorder(8, 0, 8, 0)
        ));

        p.add(label(date, 11, Font.BOLD, RED));

        p.add(Box.createVerticalStrut(4));

        p.add(label(
                "<html>" + text + "</html>",
                15, Font.BOLD, NAVY
        ));

        p.setAlignmentX(0);

        return p;
    }

    // Build floating SenatorAI chatbot
    private JPanel buildChat() {

        JPanel card = panel(
                new BorderLayout(), Color.WHITE
        );

        card.setBorder(new CompoundBorder(
                new LineBorder(
                        new Color(188, 198, 211), 1, true
                ),
                new EmptyBorder(0, 0, 0, 0)
        ));

        // Chat header
        JPanel header = panel(
                new BorderLayout(9, 0), NAVY
        );

        header.setBorder(
                new EmptyBorder(13, 14, 12, 10)
        );

        header.add(
                new Mark(null, 42, 42),
                BorderLayout.WEST
        );

        JPanel heading = vertical(NAVY);

        heading.add(label(
                "SenatorAI-CS",
                19, Font.BOLD, Color.WHITE
        ));

        status = label(
                "Computer science assistant",
                11, Font.PLAIN,
                new Color(213, 224, 239)
        );

        heading.add(status);

        header.add(heading, BorderLayout.CENTER);

        // Minimize button
        JButton minimize = button(
                "−", NAVY, Color.WHITE
        );

        minimize.setFont(font(Font.BOLD, 20));
        minimize.setToolTipText("Minimize chat");

        minimize.addActionListener(e -> {
            open = false;
            arrange();
        });

        header.add(minimize, BorderLayout.EAST);

        JPanel top = vertical(Color.WHITE);

        top.add(header);

        JPanel rule = panel(null, RED);

        height(rule, 4);

        top.add(rule);

        card.add(top, BorderLayout.NORTH);

        // Scrollable message area
        messages = vertical(PALE);

        messages.setBorder(
                new EmptyBorder(13, 12, 10, 12)
        );

        messageScroll = new JScrollPane(
                messages,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        messageScroll.setBorder(null);

        messageScroll.getVerticalScrollBar()
                .setUnitIncrement(16);

        messageScroll.getViewport().setBackground(PALE);

        card.add(messageScroll, BorderLayout.CENTER);

        // Welcome message
        addMessage(
                false,
                "Hi! I'm SenatorAI-CS. Ask about computer science courses, pathways, programming or fictional demo class materials."
        );

        // Suggested questions
        JPanel suggestions = vertical(PALE);

        suggestions.setAlignmentX(0);

        JLabel ask = label(
                "TRY ASKING",
                10, Font.BOLD, MUTED
        );

        ask.setBorder(new EmptyBorder(3, 3, 6, 0));

        suggestions.add(ask);

        String[] prompts = {
                "What courses can I start in grade 10?",
                "What computer science classes are offered?",
                "Explain the difference between IB CS SL and HL."
        };

        for (String prompt : prompts) {

            JButton chip = button(
                    prompt, Color.WHITE, NAVY
            );

            chip.setFont(font(Font.PLAIN, 12));
            chip.setAlignmentX(0);

            chip.setBorder(
                    new EmptyBorder(7, 10, 7, 10)
            );

            chip.addActionListener(e -> {

                if (!busy) {
                    input.setText(prompt);
                    sendMessage();
                }
            });

            suggestions.add(chip);

            suggestions.add(Box.createVerticalStrut(5));
        }

        messages.add(suggestions);

        // Message input section
        JPanel bottom = vertical(Color.WHITE);

        bottom.setBorder(
                new EmptyBorder(10, 12, 10, 12)
        );

        JPanel compose = panel(
                new BorderLayout(7, 0),
                Color.WHITE
        );

        input = new JTextField() {

            @Override
            protected void paintComponent(Graphics g) {

                super.paintComponent(g);

                if (getText().isEmpty()
                        && !isFocusOwner()
                        && isEnabled()) {

                    Graphics2D q = (Graphics2D) g.create();

                    q.setColor(MUTED);
                    q.setFont(getFont());

                    q.drawString(
                            "Ask about computer science...",
                            getInsets().left,
                            (getHeight()
                                    + q.getFontMetrics().getAscent()
                                    - q.getFontMetrics().getDescent()) / 2
                    );

                    q.dispose();
                }
            }
        };

        input.setFont(font(Font.PLAIN, 14));

        input.setToolTipText(
                "Ask a computer science question"
        );

        input.setBorder(new CompoundBorder(
                new LineBorder(LINE, 1, true),
                new EmptyBorder(9, 10, 9, 10)
        ));

        send = button("Send  ↑", RED, Color.WHITE);

        send.setPreferredSize(new Dimension(82, 40));

        compose.add(input, BorderLayout.CENTER);
        compose.add(send, BorderLayout.EAST);

        bottom.add(compose);

        JLabel note = label(
                "AI can make mistakes. Verify course details with Ms. Medina.",
                10, Font.PLAIN, MUTED
        );

        note.setBorder(new EmptyBorder(8, 0, 0, 0));
        note.setAlignmentX(0.5f);

        bottom.add(note);

        JLabel demo = label(
                "Student prototype • Local knowledge base",
                10, Font.PLAIN, MUTED
        );

        demo.setAlignmentX(0.5f);

        bottom.add(demo);

        card.add(bottom, BorderLayout.SOUTH);

        // Button and Enter key functionality
        send.addActionListener(e -> sendMessage());
        input.addActionListener(e -> sendMessage());

        return card;
    }

    // A deliberately small Markdown renderer. No HTML is interpreted.
    private static void styleReply(JTextPane pane, String text, boolean user) {
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet base = new SimpleAttributeSet();
        StyleConstants.setFontFamily(base, "SansSerif");
        StyleConstants.setFontSize(base, 14);
        StyleConstants.setForeground(base, user ? Color.WHITE : INK);
        SimpleAttributeSet bold = new SimpleAttributeSet(base); StyleConstants.setBold(bold,true);
        SimpleAttributeSet italic = new SimpleAttributeSet(base); StyleConstants.setItalic(italic,true);
        SimpleAttributeSet code = new SimpleAttributeSet(base); StyleConstants.setFontFamily(code,"Monospaced"); StyleConstants.setFontSize(code,13); StyleConstants.setBackground(code,new Color(234,240,246));
        Pattern inline = Pattern.compile("`([^`\\n]+)`|\\*\\*([^*\\n]+)\\*\\*|__([^_\\n]+)__|\\*([^*\\n]+)\\*");
        try {
            if(user) { doc.insertString(0,text,base); return; }
            boolean fenced=false;
            String[] lines=text.replace("\r\n","\n").replace('\r','\n').split("\n",-1);
            for(int n=0;n<lines.length;n++) {
                String line=lines[n];
                if(line.stripLeading().startsWith("```")) { fenced=!fenced; continue; }
                if(n>0 && doc.getLength()>0) doc.insertString(doc.getLength(),"\n",base);
                if(fenced) {doc.insertString(doc.getLength(),line,code);continue;}
                Matcher heading=Pattern.compile("^\\s*#{1,6}\\s+(.+)$").matcher(line);
                if(heading.matches()){doc.insertString(doc.getLength(),heading.group(1),bold);continue;}
                line=line.replaceFirst("^\\s*[-+*]\\s+","• ");
                Matcher m=inline.matcher(line); int end=0;
                while(m.find()) {
                    doc.insertString(doc.getLength(),line.substring(end,m.start()),base);
                    if(m.group(1)!=null)doc.insertString(doc.getLength(),m.group(1),code);
                    else if(m.group(2)!=null)doc.insertString(doc.getLength(),m.group(2),bold);
                    else if(m.group(3)!=null)doc.insertString(doc.getLength(),m.group(3),bold);
                    else doc.insertString(doc.getLength(),m.group(4),italic);
                    end=m.end();
                }
                doc.insertString(doc.getLength(),line.substring(end),base);
            }
        } catch(BadLocationException e) {pane.setText(text);}
        pane.setCaretPosition(0);
    }

    // Add individual chat message bubbles
    private void addMessage(boolean user, String text) {

        JPanel line = panel(new BorderLayout(), PALE);

        line.setBorder(
                new EmptyBorder(0, 0, 11, 0)
        );

        line.setAlignmentX(0);

        JPanel stack = vertical(PALE);

        JLabel author = label(
                user ? "YOU" : "SENATORAI-CS",
                10, Font.BOLD, MUTED
        );

        author.setAlignmentX(user ? 1f : 0f);

        stack.add(author);
        stack.add(Box.createVerticalStrut(4));

        JTextPane bubble = new JTextPane();
        bubble.setEditable(false);
        bubble.setFocusable(true);
        styleReply(bubble, text, user);

        bubble.setFont(font(Font.PLAIN, 14));

        bubble.setForeground(
                user ? Color.WHITE : INK
        );

        bubble.setBackground(
                user ? NAVY : Color.WHITE
        );

        bubble.setBorder(new CompoundBorder(
                new LineBorder(
                        user ? NAVY : LINE,
                        1, true
                ),
                new EmptyBorder(9, 10, 9, 10)
        ));

        int width = Math.min(
                405,
                Math.max(
                        155,
                        chat == null || chat.getWidth() == 0
                                ? 395
                                : chat.getWidth() - 65
                )
        );

        bubble.setSize(width, Short.MAX_VALUE);

        int bh = bubble.getPreferredSize().height;

        bubble.setPreferredSize(
                new Dimension(width, bh)
        );

        bubble.setMaximumSize(
                new Dimension(width, bh)
        );

        bubble.setAlignmentX(user ? 1f : 0f);

        stack.add(bubble);

        line.add(
                stack,
                user ? BorderLayout.EAST : BorderLayout.WEST
        );

        line.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                line.getPreferredSize().height
        ));

        messages.add(line);

        refreshChat();
    }

    // Automatically scroll to the latest message
    private void refreshChat() {

        messages.revalidate();
        messages.repaint();

        SwingUtilities.invokeLater(() ->
                messageScroll.getVerticalScrollBar().setValue(
                        messageScroll.getVerticalScrollBar()
                                .getMaximum()
                )
        );
    }

    // Send question to existing AI.java
    private void sendMessage() {

        String question = input.getText().trim();

        if (question.isEmpty() || busy) {
            return;
        }

        busy = true;

        input.setText("");
        input.setEnabled(false);

        send.setEnabled(false);

        status.setText("Generating a response...");

        addMessage(true, question);

        // Thinking indicator
        typing = panel(
                new FlowLayout(FlowLayout.LEFT, 4, 5),
                PALE
        );

        typing.add(label(
                "SenatorAI is thinking...",
                12, Font.ITALIC, MUTED
        ));

        typing.setAlignmentX(0);

        typing.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 34)
        );

        messages.add(typing);

        refreshChat();

        // Background processing prevents the GUI freezing
        new SwingWorker<String, Void>() {

            @Override
            protected String doInBackground() {

                return AI.ask(question);
            }

            @Override
            protected void done() {

                messages.remove(typing);

                try {

                    String response = get();

                    if (response == null
                            || response.isBlank()) {

                        addMessage(
                                false,
                                "No response received. "
                                        + "Check Ollama and try again."
                        );

                    } else {
                        addMessage(false, response);
                    }

                } catch (Exception e) {

                    addMessage(
                            false,
                            "Unable to get a response. "
                                    + "Check that Ollama is running."
                    );
                }

                busy = false;

                status.setText(
                        "Computer science assistant"
                );

                input.setEnabled(true);
                send.setEnabled(true);

                input.requestFocusInWindow();

                refreshChat();
            }
        }.execute();
    }

    // Actual homepage screenshot mode
    private static final class ScreenshotPage
            extends JComponent implements Scrollable {

        private final BufferedImage image;

        ScreenshotPage(BufferedImage i) {
            image = i;
        }

        @Override
        public Dimension getPreferredSize() {

            int w = getParent() instanceof JViewport
                    ? getParent().getWidth()
                    : image.getWidth();

            w = Math.max(w, 1);

            return new Dimension(
                    w,
                    (int) Math.round(
                            w * (double) image.getHeight()
                                    / image.getWidth()
                    )
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D q = (Graphics2D) g.create();

            q.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            q.drawImage(
                    image,
                    0, 0,
                    getWidth(),
                    getPreferredSize().height,
                    null
            );

            q.dispose();
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(
                Rectangle r, int o, int d) {
            return 24;
        }

        public int getScrollableBlockIncrement(
                Rectangle r, int o, int d) {
            return Math.max(24, r.height - 24);
        }

        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // McMahon-inspired logo
    private static final class Mark extends JComponent {

        private final BufferedImage image;

        Mark(BufferedImage i, int w, int h) {

            image = i;
            setPreferredSize(new Dimension(w, h));
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D q = (Graphics2D) g.create();

            q.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();

            if (image != null) {

                double s = Math.min(
                        w / (double) image.getWidth(),
                        h / (double) image.getHeight()
                );

                int iw = (int) (image.getWidth() * s);
                int ih = (int) (image.getHeight() * s);

                q.drawImage(
                        image,
                        (w - iw) / 2,
                        (h - ih) / 2,
                        iw, ih, null
                );

            } else {

                q.translate(w / 2.0, h / 2.0);

                double s = Math.min(
                        w / 100.0,
                        h / 77.0
                );

                q.scale(s, s);

                q.setColor(Color.WHITE);
                q.fillRoundRect(-46, -35, 92, 70, 10, 10);

                q.setColor(NAVY);
                q.setFont(new Font("Serif", Font.BOLD, 75));

                FontMetrics fm = q.getFontMetrics();

                q.drawString(
                        "M",
                        -fm.stringWidth("M") / 2f,
                        25
                );

                q.setColor(RED);
                q.fillRect(-43, -5, 86, 18);

                q.setColor(Color.WHITE);
                q.setFont(font(Font.BOLD, 11));

                fm = q.getFontMetrics();

                q.drawString(
                        "McMAHON",
                        -fm.stringWidth("McMAHON") / 2f,
                        8
                );
            }

            q.dispose();
        }
    }

    // Quick-link icons
    private static final class Glyph extends JComponent {

        private final String kind;
        private final Color color;

        Glyph(String k, Color c) {

            kind = k;
            color = c;

            setPreferredSize(new Dimension(37, 34));
            setMaximumSize(new Dimension(37, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D q = (Graphics2D) g.create();

            q.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            q.setColor(color);

            q.setStroke(new BasicStroke(
                    2,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            switch (kind) {

                case "student":

                    q.drawPolygon(
                            new int[]{2, 18, 35, 18},
                            new int[]{11, 4, 11, 18},
                            4
                    );

                    q.drawArc(9, 10, 18, 17, 180, 180);
                    q.drawLine(32, 12, 32, 25);

                    break;

                case "family":

                    q.drawOval(14, 3, 10, 10);
                    q.drawOval(2, 8, 8, 8);
                    q.drawOval(28, 8, 8, 8);

                    q.drawRoundRect(10, 16, 17, 14, 7, 7);

                    q.drawArc(0, 17, 13, 13, 0, 180);
                    q.drawArc(25, 17, 12, 13, 0, 180);

                    break;

                case "meal":

                    q.drawOval(9, 5, 23, 23);
                    q.drawOval(13, 9, 15, 15);

                    q.drawLine(4, 3, 4, 30);
                    q.drawLine(1, 3, 1, 10);
                    q.drawLine(7, 3, 7, 10);
                    q.drawLine(1, 10, 7, 10);

                    break;

                case "bus":

                    q.drawRoundRect(4, 4, 29, 24, 5, 5);
                    q.drawRect(8, 8, 21, 10);

                    q.drawLine(18, 8, 18, 18);

                    q.fillOval(7, 25, 7, 7);
                    q.fillOval(24, 25, 7, 7);

                    break;

                case "mail":

                    q.drawRoundRect(2, 6, 33, 23, 3, 3);

                    q.drawLine(3, 7, 18, 19);
                    q.drawLine(34, 7, 18, 19);

                    break;

                default:

                    q.drawRoundRect(3, 6, 31, 25, 4, 4);

                    q.drawLine(3, 14, 34, 14);
                    q.drawLine(11, 2, 11, 10);
                    q.drawLine(26, 2, 26, 10);

                    for (int i = 0; i < 3; i++) {
                        for (int j = 0; j < 2; j++) {

                            q.fillRect(
                                    10 + i * 8,
                                    18 + j * 7,
                                    3, 3
                            );
                        }
                    }
            }

            q.dispose();
        }
    }

    // Campus image and fallback illustration
    private static final class Hero extends JComponent {

        private final BufferedImage photo;

        Hero(BufferedImage p) {
            photo = p;
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D q = (Graphics2D) g.create();

            q.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            q.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            int w = getWidth();
            int h = getHeight();

            if (photo != null) {

                double s = Math.max(
                        w / (double) photo.getWidth(),
                        h / (double) photo.getHeight()
                );

                int iw = (int) (s * photo.getWidth());
                int ih = (int) (s * photo.getHeight());

                q.drawImage(
                        photo,
                        (w - iw) / 2,
                        (h - ih) / 2,
                        iw, ih, null
                );

            } else {

                drawCampus(q, w, h);
            }

            // Image gradient
            q.setPaint(new GradientPaint(
                    0, h - 140,
                    new Color(0, 0, 0, 0),
                    0, h,
                    new Color(5, 18, 34, 170)
            ));

            q.fillRect(0, h - 140, w, 140);

            q.setColor(Color.WHITE);
            q.setFont(font(Font.BOLD, 13));

            q.drawString(
                    photo == null
                            ? "CAMPUS ILLUSTRATION • DEMO"
                            : "BRIEN McMAHON HIGH SCHOOL",
                    25, h - 23
            );

            // Decorative slideshow indicators
            q.setColor(new Color(255, 255, 255, 205));

            for (int i = 0; i < 4; i++) {

                if (i == 0) {
                    q.fillOval(
                            w / 2 - 29 + i * 19,
                            h - 25, 8, 8
                    );
                } else {
                    q.drawOval(
                            w / 2 - 29 + i * 19,
                            h - 25, 8, 8
                    );
                }
            }

            q.dispose();
        }

        private void drawCampus(
                Graphics2D graphics, int w, int h) {

            Graphics2D q = (Graphics2D) graphics.create();

            q.scale(w / 1200.0, h / 350.0);

            // Sky
            q.setPaint(new GradientPaint(
                    0, 0,
                    new Color(113, 167, 208),
                    0, 225,
                    new Color(224, 238, 246)
            ));

            q.fillRect(0, 0, 1200, 350);

            // Clouds
            q.setColor(new Color(243, 248, 252, 155));

            q.fillOval(80, 24, 174, 28);
            q.fillOval(400, 40, 160, 24);
            q.fillOval(887, 27, 213, 29);

            // Grass and pavement
            q.setColor(new Color(82, 107, 69));

            q.fillRect(0, 217, 1200, 133);

            q.setColor(new Color(198, 195, 181));

            q.fillPolygon(
                    new int[]{30, 1180, 1200, 0},
                    new int[]{253, 253, 350, 350},
                    4
            );

            // Main brick building
            q.setColor(new Color(147, 78, 59));
            q.fillRect(75, 97, 1050, 167);

            q.setColor(new Color(168, 96, 73));
            q.fillRect(75, 97, 1050, 12);

            q.setColor(new Color(208, 199, 181));

            for (int y : new int[]{115, 168, 217}) {
                q.fillRect(75, y, 1050, 5);
            }

            // Classroom windows
            for (int x = 100; x < 1110; x += 75) {

                q.setColor(new Color(223, 220, 205));

                q.fillRect(x, 130, 52, 35);
                q.fillRect(x, 183, 52, 35);

                q.setColor(new Color(65, 102, 123));

                q.fillRect(x + 3, 133, 46, 29);
                q.fillRect(x + 3, 186, 46, 29);

                q.setColor(new Color(167, 190, 201));

                q.drawLine(x + 25, 133, x + 25, 161);
                q.drawLine(x + 25, 186, x + 25, 214);
            }

            // School entrance
            q.setColor(new Color(225, 222, 209));
            q.fillRect(422, 67, 258, 202);

            q.setColor(new Color(163, 185, 192));
            q.fillRect(444, 94, 214, 135);

            q.setColor(new Color(54, 93, 120));

            for (int x = 448; x < 655; x += 43) {
                for (int y = 98; y < 225; y += 42) {

                    q.fillRect(x, y, 38, 37);
                }
            }

            q.setColor(new Color(232, 229, 220));

            q.fillRect(397, 224, 306, 14);
            q.fillRect(420, 238, 10, 40);
            q.fillRect(675, 238, 10, 40);

            q.setColor(new Color(42, 65, 78));
            q.fillRect(464, 239, 170, 34);

            q.setColor(new Color(205, 215, 219));

            for (int x = 470; x < 635; x += 32) {
                q.fillRect(x, 241, 2, 30);
            }

            // School name
            q.setColor(new Color(52, 45, 42));
            q.setFont(font(Font.BOLD, 16));

            q.drawString(
                    "BRIEN McMAHON HIGH SCHOOL",
                    95, 92
            );

            // Trees
            for (int x : new int[]{
                    35, 220, 810, 1110, 1170
            }) {

                q.setColor(new Color(96, 75, 53));
                q.fillRect(x, 156, 9, 100);

                q.setColor(new Color(53, 101, 61));
                q.fillOval(x - 35, 92, 79, 94);

                q.setColor(new Color(82, 125, 70));
                q.fillOval(x - 42, 115, 69, 74);

                q.setColor(new Color(113, 151, 80));
                q.fillOval(x - 12, 98, 48, 58);
            }

            // Entrance posts
            q.setColor(new Color(234, 230, 213));

            for (int x = 420; x < 740; x += 60) {
                q.fillRoundRect(x, 270, 7, 29, 4, 4);
            }

            q.dispose();
        }
    }

    // Launch the application
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {

                UIManager.setLookAndFeel(
                        UIManager.getCrossPlatformLookAndFeelClassName()
                );

            } catch (Exception ignored) {
            }

            new GUI().setVisible(true);
        });
    }
    /* 
    start:
    cd CustomAI
    sudo systemctl start ollama
    ollama run qwen2.5:1.5b

    stop:
    /bye
    ollama stop qwen2.5:1.5b
    sudo systemctl stop ollama
     */
}