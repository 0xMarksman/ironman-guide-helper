package com.ironmanguide;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.Test;

public class GuideDataTest
{
	@Test
	public void guideLoadsAndRequirementsResolve()
	{
		List<Guide.Section> sections = Guide.load(new Gson());
		assertEquals(7, sections.size());

		Set<String> ids = new HashSet<>();
		Set<String> unknownQuests = new TreeSet<>();
		int steps = 0;
		for (Guide.Section s : sections)
		{
			for (Guide.Step st : s.steps)
			{
				steps++;
				assertNotNull(st.text);
				assertTrue("duplicate id " + st.id, ids.add(st.id));
				if (st.skillGoal != null)
				{
					assertNotNull("unknown skill " + st.skillGoal.skill, IronmanGuidePlugin.findSkill(st.skillGoal.skill));
				}
				if (st.questStatus != null && IronmanGuidePlugin.findQuest(st.quest) == null)
				{
					unknownQuests.add(st.quest);
				}
			}
		}
		assertEquals(576, steps);
		System.out.println("Quests without auto-complete: " + unknownQuests);
		assertTrue("too many unmatched quests: " + unknownQuests, unknownQuests.size() <= 3);
	}
}
