import { AccessRequestStatus } from "./logic/server/models";
import { OptionalBoolean, SettingsBaseClass } from "./logic/settings/settingsBase";
import { SongSearch } from "./logic/songs/songSearch";
import { DocumentSearch } from "./logic/documents/documentSearch.ts";
import { MelodyTextAlignment } from "./logic/songs/abc/utils.ts";

class SettingsClass extends SettingsBaseClass {
  // System
  keepScreenAwake = true;
  appOpenedTimes = 0;
  theme = "";
  einkTheme: OptionalBoolean = null;
  enableTextSelection = true;

  // Song search
  clearSearchAfterAddedToSongList = true;
  stringSearchButtonPlacement = SongSearch.StringSearchButtonPlacement.BottomRight;
  songSearchInTitles = true;
  songSearchInVerses = true;
  songSearchSortOrder = SongSearch.OrderBy.Relevance;
  songSearchSelectedBundlesUuids: string[] = [];
  songStringSearchSelectedBundlesUuids: string[] = [];
  songSearchRememberPreviousEntry = true;

  // Songs
  songScale = 1.0;
  animateScrolling = true;
  songFadeIn = true;
  showJumpToNextVerseButton = true;
  showSongListCountBadge = true;
  useNativeFlatList = true;
  coloredVerseTitles = true;
  highlightSelectedVerses = true;
  animateAddedToSongList = true;

  // Songs melody
  songMelodyScale = 1.0;
  showMelodyForAllVerses = false;
  showMelodyOnSeparateLines = true;
  showMelodyChords = false;
  melodyShowedTimes = 0;
  melodyTextAlignment = MelodyTextAlignment.Center;

  // Songs audio
  songAudioPlaybackSpeed = 1.0;
  trackDownloads = process.env.NODE_ENV !== "development";

  // Documents
  documentsMultiKeywordSearch = true;
  documentScale = 1.0;
  documentsResetPathToRoot = false;

  // Document search
  documentSearchInTitles = true;
  documentSearchInContent = false;
  documentSearchSortOrder = DocumentSearch.OrderBy.Relevance;

  // Server authentication
  authClientName = "";
  authRequestId = "";
  authJwt = "";
  authStatus = AccessRequestStatus.UNKNOWN;
  authDeniedReason = "";

  // Updates
  autoUpdateDatabasesCheckIntervalInDays = 7;
  autoUpdateDatabasesLastCheckTimestamp = 0;
  autoUpdateOverWifiOnly = true;

  // Other
  surveyCompleted = false;
  tutorialCompleted = false;
  shareUsageData = process.env.NODE_ENV !== "development";
}

const Settings = new SettingsClass();
export default Settings;
