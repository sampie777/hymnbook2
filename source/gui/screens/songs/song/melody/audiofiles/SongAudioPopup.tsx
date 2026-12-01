import React, { useEffect, useState } from "react";
import { ActivityIndicator, Alert, ScrollView, StyleSheet, View } from "react-native";
import { ThemeContextProps, useTheme } from "../../../../../components/providers/ThemeProvider";
import ConfirmationModal from "../../../../../components/popups/ConfirmationModal";
import AudioItem from "./AudioItem";
import { Song, SongAudio } from "../../../../../../logic/db/models/songs/Songs";
import { AudioFiles } from "../../../../../../logic/songs/audiofiles/audiofiles";
import TrackPlayer from "react-native-track-player";
import { ServerAuth } from "../../../../../../logic/server/auth";
import { api } from "../../../../../../logic/api";
import { AbcMelody } from "../../../../../../logic/db/models/songs/AbcMelodies";
import { useIsMounted } from "../../../../../components/utils";
import SafeText from "../../../../../components/SafeText.tsx";
import { isConnectionError } from "../../../../../../logic/apiUtils";
import { rollbar } from "../../../../../../logic/rollbar";
import { sanitizeErrorForRollbar } from "../../../../../../logic/utils/utils.ts";

interface Props {
  song: Song;
  selectedMelody?: AbcMelody;
  onClose: () => void;
}

const SongAudioPopup: React.FC<Props> = ({ song, selectedMelody, onClose }) => {
  const isMounted = useIsMounted();
  const [isLoading, setIsLoading] = useState(false);
  const [items, setItems] = useState<SongAudio[]>([]);
  const [selectedItem, setSelectedItem] = useState<SongAudio | undefined>();
  const styles = createStyles(useTheme());

  useEffect(() => {
    fetchItems();
  }, []);

  // Set default selection
  useEffect(() => {
    if (items.length == 0) return;

    let defaultItem = items[0];
    if (selectedMelody) {
      defaultItem = items.find(it => it.name == selectedMelody.name) ?? defaultItem;
    }

    setSelectedItem(defaultItem);
  }, [items]);

  const fetchItems = () => {
    if (!isMounted()) return;
    setIsLoading(true);

    // Clone `song` as it could be set undefined in `SongDisplayScreen.tsx` while the data is being fetched
    const clonedSong = Song.clone(song);

    AudioFiles.fetchAll(clonedSong)
      .then(data => {
        if (!isMounted()) return;
        setItems(data);
      })
      .catch(error => {
        if (!isMounted()) return;
        if (!isConnectionError(error)) {
          rollbar.error("Failed to fetch audio files for song", sanitizeErrorForRollbar(error));
        }
        Alert.alert("Failed to load audio recordings", isConnectionError(error) ? "No internet connection" : "Could not fetch audio recordings from the server.");
      })
      .finally(() => {
        if (!isMounted()) return;
        setIsLoading(false);
      });
  };

  const playFile = async () => {
    const item = selectedItem;
    if (item === undefined) return;

    const initialized = await AudioFiles.initPlayer();
    if (!initialized) {
      Alert.alert("Failed to load audio", "Could not initialize the audio player.");
      return;
    }

    const jwt = ServerAuth.getJwt();
    const track = {
      url: api.songs.audio.single(item),
      headers: { "Authorization": `Bearer ${jwt}` },
      title: song.name + " - " + item.name,
      album: Song.getSongBundle(song)?.name
    };

    await TrackPlayer.reset();
    await TrackPlayer.add(track);
    await TrackPlayer.play();
    onClose();
  };

  return <ConfirmationModal isOpen={true}
                            title={"Select audio file"}
                            confirmText={"Play"}
                            invertConfirmColor={true}
                            onClose={onClose}
                            onConfirm={selectedItem === undefined ? undefined : playFile}
                            showCloseButton={true}>
    <View style={styles.container}>
      <SafeText style={styles.text}>
        Currently, all audio files come from an online server. Mobile data/WiFi will be used to download and play the
        selected audio file.
      </SafeText>

      {!isLoading ? undefined :
        <ActivityIndicator style={styles.loadingIcon}
                           color={styles.loadingIcon.color} />}

      {isLoading ? undefined :
        <ScrollView style={styles.list}>
          {items.length > 0
            ? items.map(it => <AudioItem key={it.uuid}
                                         item={it}
                                         isSelected={selectedItem?.uuid === it.uuid}
                                         onPress={() => setSelectedItem(it)} />)
            : <SafeText style={styles.text}>There are no audio files for this song, yet.</SafeText>}
        </ScrollView>
      }
    </View>
  </ConfirmationModal>;
};

const createStyles = ({ colors }: ThemeContextProps) => StyleSheet.create({
  container: {
    alignSelf: "stretch",
    minWidth: "90%",
    marginRight: -10,
    marginBottom: -30
  },
  text: {
    paddingTop: 10,
    color: colors.text.default
  },
  loadingIcon: {
    color: colors.text.lighter,
    marginTop: 15
  },

  list: {
    marginTop: 10
  }
});

export default SongAudioPopup;
