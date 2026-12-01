import { Song, SongAudio } from "../../db/models/songs/Songs";
import { Server } from "../../server/server";
import TrackPlayer, {
  AndroidAudioContentType,
  AppKilledPlaybackBehavior,
  Capability,
  IOSCategory,
  IOSCategoryMode,
  RepeatMode
} from "react-native-track-player";
import { rollbar } from "../../rollbar";
import { executeInForeGround, sanitizeErrorForRollbar } from "../../utils/utils.ts";
import Settings from "../../../settings";

export namespace AudioFiles {
  let isInitialized = false;
  let initPromise: Promise<boolean> | undefined;

  export const isPlayerInitialized = () => isInitialized;

  export const fetchAll = (song: Song): Promise<SongAudio[]> => {
    return Server.fetchAudioFilesForSong(song);
  };

  export const initPlayer = async (): Promise<boolean> => {
    if (!isInitialized) {
      initPromise ??= executeInForeGround(setupPlayer).finally(() => {
        initPromise = undefined;
      });
      try {
        isInitialized = await initPromise;
      } catch (error) {
        rollbar.error("Failed to init track player", sanitizeErrorForRollbar(error));
      }
    }

    if (isInitialized) {
      try {
        // Do this at every init player, as the setting may have changed
        await TrackPlayer.setRate(Settings.songAudioPlaybackSpeed);
      } catch (error) {
        rollbar.error("Failed to set track player playback rate", sanitizeErrorForRollbar(error));
      }
    }

    return isInitialized;
  };

  const setupPlayer = async (): Promise<boolean> => {
    try {
      await TrackPlayer.setupPlayer({
        backBuffer: 120,
        androidAudioContentType: AndroidAudioContentType.Music,
        iosCategory: IOSCategory.Playback,
        iosCategoryMode: IOSCategoryMode.Default
      });
    } catch (error) {
      if (error instanceof Error && error.message === "The player has already been initialized via setupPlayer.") {
        return true;
      }
      rollbar.error("Failed to setup track player", sanitizeErrorForRollbar(error));
      return false;
    }

    await TrackPlayer.updateOptions({
      android: {
        appKilledPlaybackBehavior: AppKilledPlaybackBehavior.StopPlaybackAndRemoveNotification
      },
      capabilities: [
        Capability.Play,
        Capability.Pause,
        Capability.JumpBackward,
        Capability.Stop
      ],
      progressUpdateEventInterval: 2
    });
    await TrackPlayer.setRepeatMode(RepeatMode.Off);
    return true;
  };
}
