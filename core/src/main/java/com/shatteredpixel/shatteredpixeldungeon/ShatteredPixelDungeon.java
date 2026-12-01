/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PlatformSupport;

import java.io.File;
import java.io.IOException;

import fernandog.tcc.AutoEncoderv3;
import fernandog.tcc.PixelDungeonEvaluator;
import fernandog.tcc.PixelDungeonNEAT;

public class ShatteredPixelDungeon extends Game {

	//rankings from v1.2.3 and older use a different score formula, so this reference is kept
	public static final int v1_2_3 = 628;

	//savegames from versions older than v2.5.4 are no longer supported, and data from them is ignored
	public static final int v2_5_4 = 802;

	public static final int v3_0_2 = 833;
	public static final int v3_1_1 = 850;
	public static final int v3_2_5 = 877;
	public static final int v3_3_0 = 883;
	
	public ShatteredPixelDungeon( PlatformSupport platform ) {
		super( sceneClass == null ? WelcomeScene.class : sceneClass, platform );

		//pre-v3.3.0
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class,
				"com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey" );

	}
	
	@Override
	public void create() {
		super.create();

		updateSystemUI();
		SPDAction.loadBindings();

		Music.INSTANCE.enable( SPDSettings.music() );
		Music.INSTANCE.volume( SPDSettings.musicVol()*SPDSettings.musicVol()/100f );
		Sample.INSTANCE.enable( SPDSettings.soundFx() );
		Sample.INSTANCE.volume( SPDSettings.SFXVol()*SPDSettings.SFXVol()/100f );

		Sample.INSTANCE.load( Assets.Sounds.all );

		try {
			File file = new File(PixelDungeonEvaluator.docRelatorio);
			if (file.delete()) {
				System.out.println("File deleted successfully");
			}
			else {
				System.out.println("Failed to delete the file");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		// TCC - Inicia jogo dentro do processo do NEAT
//		PixelDungeonNEAT.neatThread.start();
		//TCC - DEBUG - Inicia o jogo em uma partida
//		PixelDungeonEvaluator.createNewGame();
		//TCC - Avaliacao resultados
//		String teste = SPDSettings.customSeed();
		PixelDungeonEvaluator pdeval = new PixelDungeonEvaluator(PixelDungeonNEAT.createConficPublic());
		new Thread(() -> pdeval.evaluatePopulationResult(1)).start();
//		pdeval.evaluatePopulationResult(false, 20);

		//TCC debugar autoencoder
//		new Thread(ShatteredPixelDungeon::testeAutoencoder).start();
    }

//	public static void testeAutoencoder() {
//		try {
//			//resultados promissores: 100 iterações hiddenSize=64 latentSize=32 ~250 frames
//
//			PixelDungeonEvaluator.autoencoder = new AutoEncoderv3(PixelDungeonNEAT.imagesWidth*PixelDungeonNEAT.imagesHeight, 64, 32);
//			byte[][] frames = PixelDungeonEvaluator.screenshotUtil.loadFrames(1000);
////			PixelDungeonEvaluator.autoencoder.train(new byte[][]{frames[0]}, 200);
//			PixelDungeonEvaluator.autoencoder.train(frames, 500);
//			PixelDungeonEvaluator.autoencoder.save(true);
//			PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(PixelDungeonEvaluator.screenshotUtil.unpack(frames[0]), "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/overfitTesteOriginal.png");
//			float[] latent = PixelDungeonEvaluator.autoencoder.reconstruct(frames[0]);
//			PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(latent, "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/overfitTeste.png");
//		} catch (Exception e) {
//			e.printStackTrace();
////			throw e;
//		}
////		try {
////			byte[][] frames = PixelDungeonEvaluator.autoencoder.loadFrames(50);      // or the PNG loader from earlier
////			System.out.println("FRAMES CARREGADOS");
////			PixelDungeonEvaluator.autoencoder.fitMean(frames);
////			PixelDungeonEvaluator.autoencoder.overfitOne(frames[0], 300);                 // 1) check that it can learn at all
////
////			float[] img = PixelDungeonEvaluator.autoencoder.reconstruct(frames[0]);
////			PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(img, "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/overfitTeste.png");
////
////			PixelDungeonEvaluator.autoencoder.train(frames, 50, 16);                     // 2) real training; early stopping decides when to quit
////
////			PixelDungeonEvaluator.autoencoder.save();
////		} catch (IOException e) {
////			e.printStackTrace();
////			throw new RuntimeException(e);
////		}
//	}

	@Override
	public void finish() {
		if (!DeviceCompat.isiOS()) {
			super.finish();
		} else {
			//can't exit on iOS (Apple guidelines), so just go to title screen
			switchScene(TitleScene.class);
		}
	}

	public static void switchNoFade(Class<? extends PixelScene> c){
		switchNoFade(c, null);
	}

	public static void switchNoFade(Class<? extends PixelScene> c, SceneChangeCallback callback) {
		PixelScene.noFade = true;
		switchScene( c, callback );
	}
	
	public static void seamlessResetScene(SceneChangeCallback callback) {
		if (scene() instanceof PixelScene){
			((PixelScene) scene()).saveWindows();
			switchNoFade((Class<? extends PixelScene>) sceneClass, callback );
		} else {
			resetScene();
		}
	}
	
	public static void seamlessResetScene(){
		seamlessResetScene(null);
	}
	
	@Override
	protected void switchScene() {
		super.switchScene();
		if (scene instanceof PixelScene){
			((PixelScene) scene).restoreWindows();
		}
	}
	
	@Override
	public void resize( int width, int height ) {
		if (width == 0 || height == 0){
			return;
		}

		if (scene instanceof PixelScene &&
				(height != Game.height || width != Game.width)) {
			PixelScene.noFade = true;
			((PixelScene) scene).saveWindows();
		}

		super.resize( width, height );

		updateDisplaySize();

	}
	
	@Override
	public void destroy(){
		super.destroy();
		GameScene.endActorThread();
	}
	
	public void updateDisplaySize(){
		platform.updateDisplaySize();
	}

	public static void updateSystemUI() {
		platform.updateSystemUI();
	}
}