package com.ironmanguide;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Guide data scraped from ironman.guide (see tools/extract.py). */
final class Guide
{
	static final class Section
	{
		String id;
		String slug;
		String title;
		String description;
		List<Step> steps;

		@Override
		public String toString()
		{
			return id + " " + title;
		}
	}

	static final class Step
	{
		String id;
		String text;
		String note;
		String updateNote;
		String location;
		String quest;
		/** "start", "complete" or null. */
		String questStatus;
		SkillGoal skillGoal;
		boolean hcim;
		List<String> items;
		List<Link> links;
	}

	static final class SkillGoal
	{
		String skill;
		int level;
	}

	static final class Link
	{
		String type;
		String url;
		String text;
	}

	static List<Section> load(Gson gson)
	{
		try (Reader r = new InputStreamReader(Guide.class.getResourceAsStream("guide.json"), StandardCharsets.UTF_8))
		{
			return gson.fromJson(r, new TypeToken<List<Section>>(){}.getType());
		}
		catch (Exception e)
		{
			throw new IllegalStateException("Unable to load guide.json", e);
		}
	}

	private Guide()
	{
	}
}
