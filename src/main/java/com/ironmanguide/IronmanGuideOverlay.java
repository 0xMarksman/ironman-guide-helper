package com.ironmanguide;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

class IronmanGuideOverlay extends OverlayPanel
{
	private final IronmanGuidePlugin plugin;
	private final IronmanGuideConfig config;

	@Inject
	IronmanGuideOverlay(IronmanGuidePlugin plugin, IronmanGuideConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Guide.Step step = plugin.getCurrentStep();
		if (!config.showOverlay() || step == null)
		{
			return null;
		}

		panelComponent.setPreferredSize(new Dimension(220, 0));
		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Ironman Guide " + step.id)
			.color(Color.ORANGE)
			.build());
		line(step.text, Color.WHITE);

		if (config.showNotes())
		{
			if (step.location != null)
			{
				line("Location: " + step.location, Color.LIGHT_GRAY);
			}
			if (step.quest != null)
			{
				line("Quest: " + step.quest, Color.CYAN);
			}
			if (step.items != null && !step.items.isEmpty())
			{
				line("Bring: " + String.join(", ", step.items), Color.LIGHT_GRAY);
			}
			if (step.note != null)
			{
				line((step.hcim ? "HCIM: " : "Note: ") + step.note, Color.YELLOW);
			}
		}
		return super.render(graphics);
	}

	private void line(String text, Color color)
	{
		panelComponent.getChildren().add(LineComponent.builder().left(text).leftColor(color).build());
	}
}
