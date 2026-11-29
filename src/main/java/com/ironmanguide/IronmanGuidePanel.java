package com.ironmanguide;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;

class IronmanGuidePanel extends PluginPanel
{
	private static final int TEXT_WIDTH = 150;
	private static final Color CURRENT_BG = new Color(0x3a3020);

	private final IronmanGuidePlugin plugin;
	private final JProgressBar overall = new JProgressBar();
	private final JComboBox<Guide.Section> sectionBox;
	private final JLabel sectionProgress = new JLabel();
	private final JPanel currentCard = new JPanel(new BorderLayout(0, 6));
	private final JCheckBox hideCompleted = new JCheckBox("Hide completed");
	private final JPanel stepList = new JPanel();
	private final JScrollPane scroll = new JScrollPane();
	private boolean updating;

	IronmanGuidePanel(IronmanGuidePlugin plugin)
	{
		super(false);
		this.plugin = plugin;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel title = new JLabel("Ironman Guide");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		header.add(left(title));
		header.add(Box.createVerticalStrut(6));

		overall.setStringPainted(true);
		overall.setForeground(ColorScheme.PROGRESS_COMPLETE_COLOR);
		overall.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.add(left(overall));
		header.add(Box.createVerticalStrut(6));

		sectionBox = new JComboBox<>(plugin.getSections().toArray(new Guide.Section[0]));
		sectionBox.setToolTipText("Guide section");
		sectionBox.addActionListener(e ->
		{
			if (!updating && sectionBox.getSelectedItem() != null)
			{
				plugin.selectSection((Guide.Section) sectionBox.getSelectedItem());
				SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
			}
		});
		header.add(left(sectionBox));
		header.add(Box.createVerticalStrut(4));

		sectionProgress.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		sectionProgress.setFont(FontManager.getRunescapeSmallFont());
		header.add(left(sectionProgress));
		header.add(Box.createVerticalStrut(8));

		currentCard.setBackground(CURRENT_BG);
		currentCard.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, ColorScheme.BRAND_ORANGE),
			BorderFactory.createEmptyBorder(6, 6, 6, 6)));
		header.add(left(currentCard));
		header.add(Box.createVerticalStrut(6));

		JPanel options = new JPanel(new BorderLayout());
		options.setOpaque(false);
		hideCompleted.setOpaque(false);
		hideCompleted.addActionListener(e -> rebuild());
		options.add(hideCompleted, BorderLayout.WEST);
		JButton reset = smallButton("Reset");
		reset.setToolTipText("Untick every step in this section");
		reset.addActionListener(e ->
		{
			Guide.Section s = plugin.getSelectedSection();
			if (JOptionPane.showConfirmDialog(this, "Reset progress for section " + s.id + "?", "Ironman Guide",
				JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
			{
				plugin.resetSection(s);
			}
		});
		options.add(reset, BorderLayout.EAST);
		header.add(left(options));

		stepList.setLayout(new BoxLayout(stepList, BoxLayout.Y_AXIS));
		stepList.setBackground(ColorScheme.DARK_GRAY_COLOR);
		JPanel listWrap = new JPanel(new BorderLayout());
		listWrap.setBackground(ColorScheme.DARK_GRAY_COLOR);
		listWrap.add(stepList, BorderLayout.NORTH);
		scroll.setViewportView(listWrap);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		scroll.setBorder(null);

		add(header, BorderLayout.NORTH);
		add(scroll, BorderLayout.CENTER);
		rebuild();
	}

	/** Re-render everything from plugin state. Swing thread only. */
	void rebuild()
	{
		Guide.Section section = plugin.getSelectedSection();
		Guide.Step current = plugin.getCurrentStep();

		updating = true;
		sectionBox.setSelectedItem(section);
		updating = false;

		int total = plugin.totalSteps();
		int done = plugin.totalCompleted();
		overall.setMaximum(total);
		overall.setValue(done);
		overall.setString("Overall " + done + " / " + total + " (" + (done * 100 / Math.max(total, 1)) + "%)");

		sectionProgress.setText("Section " + plugin.completedCount(section) + " / " + section.steps.size());

		buildCurrentCard(section, current);

		stepList.removeAll();
		for (Guide.Step st : section.steps)
		{
			if (hideCompleted.isSelected() && plugin.isComplete(st))
			{
				continue;
			}
			stepList.add(stepRow(st, st == current));
		}
		stepList.revalidate();
		stepList.repaint();
	}

	private void buildCurrentCard(Guide.Section section, Guide.Step current)
	{
		currentCard.removeAll();
		JLabel heading = new JLabel(current == null ? "Section complete!" : "Current step  " + current.id);
		heading.setForeground(ColorScheme.BRAND_ORANGE);
		heading.setFont(FontManager.getRunescapeSmallFont());
		currentCard.add(heading, BorderLayout.NORTH);

		if (current == null)
		{
			currentCard.add(html(esc(section.description), ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
		}
		else
		{
			currentCard.add(html(details(current, true), Color.WHITE), BorderLayout.CENTER);

			JPanel buttons = new JPanel(new GridLayout(0, 2, 4, 4));
			buttons.setOpaque(false);
			JButton doneBtn = smallButton("Done");
			doneBtn.addActionListener(e -> plugin.setComplete(current, true));
			buttons.add(doneBtn);
			JButton web = smallButton("Website");
			web.setToolTipText("Open this section on ironman.guide");
			web.addActionListener(e -> LinkBrowser.browse("https://ironman.guide/guide/" + section.slug));
			buttons.add(web);
			if (current.links != null)
			{
				for (Guide.Link link : current.links)
				{
					JButton b = smallButton(link.text != null ? link.text : "Link");
					b.setToolTipText(link.url);
					b.addActionListener(e -> LinkBrowser.browse(link.url));
					buttons.add(b);
				}
			}
			currentCard.add(buttons, BorderLayout.SOUTH);
		}
		currentCard.revalidate();
		currentCard.repaint();
	}

	private JPanel stepRow(Guide.Step st, boolean isCurrent)
	{
		boolean done = plugin.isComplete(st);
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setBackground(isCurrent ? CURRENT_BG : ColorScheme.DARK_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, ColorScheme.DARKER_GRAY_COLOR),
			BorderFactory.createEmptyBorder(4, 4, 4, 4)));

		JCheckBox box = new JCheckBox();
		box.setSelected(done);
		box.setOpaque(false);
		box.setToolTipText(done ? "Mark as not done" : "Mark as done");
		box.addActionListener(e -> plugin.setComplete(st, box.isSelected()));
		JPanel boxWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		boxWrap.setOpaque(false);
		boxWrap.add(box);
		row.add(boxWrap, BorderLayout.WEST);

		String text = esc(st.text);
		if (st.quest != null)
		{
			text += " <font color='#7fd3ff'>[" + esc(st.quest) + "]</font>";
		}
		Color color = done ? ColorScheme.MEDIUM_GRAY_COLOR : isCurrent ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR;
		JLabel label = html(done ? "<s>" + text + "</s>" : text, color);
		label.setToolTipText("<html><body style='width:250px'>" + details(st, false) + "</body></html>");
		row.add(label, BorderLayout.CENTER);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		return row;
	}

	/** HTML describing a step: text plus location, quest, goal, items and notes. */
	private static String details(Guide.Step st, boolean card)
	{
		StringBuilder sb = new StringBuilder();
		if (!card)
		{
			sb.append("<b>").append(st.id).append("</b> ");
		}
		sb.append(esc(st.text));
		if (st.location != null)
		{
			sb.append("<br><font color='#aaaaaa'>Location: ").append(esc(st.location)).append("</font>");
		}
		if (st.quest != null)
		{
			sb.append("<br><font color='#7fd3ff'>Quest: ").append(esc(st.quest));
			if (st.questStatus != null)
			{
				sb.append(" (").append(st.questStatus).append(")");
			}
			sb.append("</font>");
		}
		if (st.skillGoal != null)
		{
			sb.append("<br><font color='#9be67d'>Goal: ").append(st.skillGoal.level).append(' ')
				.append(esc(st.skillGoal.skill)).append("</font>");
		}
		if (st.items != null && !st.items.isEmpty())
		{
			sb.append("<br><font color='#aaaaaa'>Bring: ").append(esc(String.join(", ", st.items))).append("</font>");
		}
		if (st.note != null)
		{
			sb.append("<br><font color='#ffd966'>").append(st.hcim ? "HCIM: " : "Note: ").append(esc(st.note)).append("</font>");
		}
		if (st.updateNote != null)
		{
			sb.append("<br><font color='#ff9966'>Update: ").append(esc(st.updateNote)).append("</font>");
		}
		return sb.toString();
	}

	private static JLabel html(String body, Color color)
	{
		JLabel l = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + body + "</body></html>");
		l.setForeground(color);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setVerticalAlignment(JLabel.TOP);
		return l;
	}

	private static JButton smallButton(String text)
	{
		JButton b = new JButton(text);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setFocusPainted(false);
		return b;
	}

	private static <T extends JComponent> T left(T c)
	{
		c.setAlignmentX(LEFT_ALIGNMENT);
		return c;
	}

	private static String esc(String s)
	{
		return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
