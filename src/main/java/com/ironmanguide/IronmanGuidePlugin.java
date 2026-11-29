package com.ironmanguide;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Ironman Guide",
	description = "Track the ironman.guide progression steps from the sidebar",
	tags = {"ironman", "guide", "progress", "quest", "helper", "efficient"}
)
public class IronmanGuidePlugin extends Plugin
{
	static final String GROUP = "ironmanguide";
	private static final String KEY_COMPLETED = "completed";
	private static final String KEY_SECTION = "section";

	private static final Map<String, Quest> QUESTS = new HashMap<>();

	static
	{
		for (Quest q : Quest.values())
		{
			QUESTS.put(normalize(q.getName()), q);
		}
		// ironman.guide spelling -> RuneLite spelling
		alias("Desert Treasure", "Desert Treasure I");
		alias("Desert Treasure II", "Desert Treasure II - The Fallen Empire");
		alias("Garden of Tranquility", "Garden of Tranquillity");
		alias("Hand in the Sand", "The Hand in the Sand");
		alias("Rag and Bone Man", "Rag and Bone Man I");
		alias("Vampire Slayer", "Vampyre Slayer");
	}

	private static void alias(String guideName, String runeliteName)
	{
		Quest q = QUESTS.get(normalize(runeliteName));
		if (q != null)
		{
			QUESTS.put(normalize(guideName), q);
		}
	}

	@Inject
	private Client client;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private IronmanGuideOverlay overlay;

	@Inject
	private IronmanGuideConfig config;

	@Inject
	private Gson gson;

	@Getter
	private List<Guide.Section> sections;

	@Getter
	private volatile Guide.Section selectedSection;

	private final Set<String> completed = ConcurrentHashMap.newKeySet();
	/** Steps the user unticked this session; auto-complete leaves them alone. */
	private final Set<String> manuallyUnchecked = ConcurrentHashMap.newKeySet();

	private IronmanGuidePanel panel;
	private NavigationButton navButton;
	private volatile boolean dirty;

	@Override
	protected void startUp()
	{
		sections = Guide.load(gson);

		completed.clear();
		String saved = configManager.getConfiguration(GROUP, KEY_COMPLETED);
		if (saved != null && !saved.isEmpty())
		{
			completed.addAll(Arrays.asList(saved.split(",")));
		}

		String savedSection = configManager.getConfiguration(GROUP, KEY_SECTION);
		selectedSection = sections.stream().filter(s -> s.id.equals(savedSection)).findFirst()
			.orElseGet(() -> sections.stream().filter(s -> completedCount(s) < s.steps.size()).findFirst().orElse(sections.get(0)));

		panel = new IronmanGuidePanel(this);
		navButton = NavigationButton.builder()
			.tooltip("Ironman Guide")
			.icon(icon())
			.priority(6)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(overlay);
		dirty = true;
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		overlayManager.remove(overlay);
		panel = null;
	}

	boolean isComplete(Guide.Step step)
	{
		return completed.contains(step.id);
	}

	int completedCount(Guide.Section section)
	{
		return (int) section.steps.stream().filter(this::isComplete).count();
	}

	int totalSteps()
	{
		return sections.stream().mapToInt(s -> s.steps.size()).sum();
	}

	int totalCompleted()
	{
		return completed.size();
	}

	/** First unticked step of the selected section — the one Quest Helper would call "current". */
	Guide.Step getCurrentStep()
	{
		Guide.Section s = selectedSection;
		return s == null ? null : s.steps.stream().filter(st -> !isComplete(st)).findFirst().orElse(null);
	}

	void selectSection(Guide.Section section)
	{
		selectedSection = section;
		configManager.setConfiguration(GROUP, KEY_SECTION, section.id);
		refreshPanel();
	}

	/** Called from the panel (Swing thread). */
	void setComplete(Guide.Step step, boolean done)
	{
		if (done)
		{
			completed.add(step.id);
			manuallyUnchecked.remove(step.id);
		}
		else
		{
			completed.remove(step.id);
			manuallyUnchecked.add(step.id);
		}
		save();

		// Section finished: move on to the next one automatically.
		Guide.Section s = selectedSection;
		int i = sections.indexOf(s);
		if (done && getCurrentStep() == null && i >= 0 && i + 1 < sections.size())
		{
			selectSection(sections.get(i + 1));
		}
		else
		{
			refreshPanel();
		}
	}

	void resetSection(Guide.Section section)
	{
		section.steps.forEach(st ->
		{
			completed.remove(st.id);
			manuallyUnchecked.add(st.id);
		});
		save();
		refreshPanel();
	}

	private void save()
	{
		configManager.setConfiguration(GROUP, KEY_COMPLETED, String.join(",", completed));
	}

	private void refreshPanel()
	{
		IronmanGuidePanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::rebuild);
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged e)
	{
		dirty = true;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged e)
	{
		dirty = true;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		if (e.getGameState() == GameState.LOGGED_IN)
		{
			dirty = true;
		}
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		// ponytail: rescans every conditioned step at most every 5 ticks; fine for ~200 steps.
		if (!dirty || !config.autoComplete() || client.getTickCount() % 5 != 0)
		{
			return;
		}
		dirty = false;

		Map<Quest, QuestState> questStates = new HashMap<>();
		boolean changed = false;
		for (Guide.Section section : sections)
		{
			for (Guide.Step st : section.steps)
			{
				if (isComplete(st) || manuallyUnchecked.contains(st.id) || !requirementsMet(st, questStates))
				{
					continue;
				}
				completed.add(st.id);
				changed = true;
			}
		}

		if (changed)
		{
			save();
			refreshPanel();
		}
	}

	/** A step auto-completes only when it has a checkable requirement and all of them are met. */
	private boolean requirementsMet(Guide.Step st, Map<Quest, QuestState> questStates)
	{
		if (st.skillGoal == null && st.questStatus == null)
		{
			return false;
		}

		if (st.skillGoal != null)
		{
			Skill skill = findSkill(st.skillGoal.skill);
			if (skill == null || client.getRealSkillLevel(skill) < st.skillGoal.level)
			{
				return false;
			}
		}

		if (st.questStatus != null)
		{
			Quest quest = findQuest(st.quest);
			if (quest == null)
			{
				return false;
			}
			QuestState state = questStates.computeIfAbsent(quest, q -> q.getState(client));
			boolean met = "complete".equals(st.questStatus) ? state == QuestState.FINISHED : state != QuestState.NOT_STARTED;
			if (!met)
			{
				return false;
			}
		}
		return true;
	}

	/** Guide says "runecrafting", RuneLite says "Runecraft": match by prefix. */
	static Skill findSkill(String name)
	{
		String n = normalize(name);
		for (Skill s : Skill.values())
		{
			if (n.startsWith(normalize(s.getName())))
			{
				return s;
			}
		}
		return null;
	}

	static Quest findQuest(String name)
	{
		return name == null ? null : QUESTS.get(normalize(name));
	}

	private static String normalize(String name)
	{
		return name.toLowerCase().replaceAll("[^a-z0-9]", "");
	}

	private static BufferedImage icon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setColor(new Color(0x6b6b6b));
		g.fillRoundRect(1, 1, 14, 14, 5, 5);
		g.setColor(Color.WHITE);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
		g.drawString("I", 6, 12);
		g.dispose();
		return img;
	}

	@Provides
	IronmanGuideConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(IronmanGuideConfig.class);
	}
}
