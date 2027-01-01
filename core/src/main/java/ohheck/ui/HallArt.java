package ohheck.ui;

import java.util.List;

import com.badlogic.gdx.graphics.Texture;

/*
 * The pictures of one chapter's hall: the wall behind its doors, its doors, their frames and signs, the champion's room
 * with his door, and the corridor behind it. Those of a kind are the same size in every chapter.
 */
public final class HallArt {

	public final Assets.OnDemand wall, leaves, frames, signs, room, championsLeaves, championsFrame, passage;
	public final Texture bar, lantern;

	HallArt(Assets assets, int chapter, boolean castle) {
		String mine = "_ch" + chapter;
		wall = assets.big("images/hall" + mine + ".jpg");
		leaves = assets.cutout("images/door_leaves" + mine);
		frames = assets.cutout("images/door_frames" + mine);
		signs = assets.cutout("images/door_signs" + mine);
		room = assets.big(castle ? "images/castle_wall.jpg" : "images/room" + mine + ".jpg");
		championsLeaves = assets.cutout(castle ? "images/castle_leaves" : "images/champions_leaves" + mine);
		championsFrame = assets.cutout(castle ? "images/castle_front" : "images/champions_frame" + mine);
		passage = assets.cutout("images/passage" + mine);
		bar = assets.mipmapped("images/door_bar" + mine + ".png");
		lantern = assets.mipmapped("images/lantern" + mine + ".png");
	}

	public void prepare() {
		for (Assets.OnDemand picture : List.of(wall, leaves, frames, signs, room, championsLeaves, championsFrame)) {
			picture.prepare();
		}
	}
}
