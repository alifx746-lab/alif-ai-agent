import { getYouTubeAccessToken, refreshYouTubeAccessToken } from "./youtube-oauth.js";

async function youtubeGet(url) {
  let token = await getYouTubeAccessToken();
  let response = await fetch(url, { headers: { authorization: "Bearer " + token } });
  if (response.status === 401) {
    token = await refreshYouTubeAccessToken();
    response = await fetch(url, { headers: { authorization: "Bearer " + token } });
  }
  const data = await response.json();
  if (!response.ok) {
    const reason = data?.error?.errors?.[0]?.reason;
    throw new Error(data?.error?.message || reason || "YouTube Data API request failed.");
  }
  return data;
}

export async function getMyYouTubeChannel() {
  const url = new URL("https://youtube.googleapis.com/youtube/v3/channels");
  url.search = new URLSearchParams({ part: "snippet,statistics,contentDetails", mine: "true" }).toString();
  const data = await youtubeGet(url);
  const channel = data.items?.[0];
  if (!channel) throw new Error("No YouTube channel was returned for this Google account.");
  return {
    id: channel.id,
    title: channel.snippet?.title || "",
    description: channel.snippet?.description || "",
    customUrl: channel.snippet?.customUrl || "",
    publishedAt: channel.snippet?.publishedAt || "",
    thumbnails: channel.snippet?.thumbnails || {},
    statistics: {
      views: channel.statistics?.viewCount || "0",
      subscribers: channel.statistics?.subscriberCount || "0",
      videos: channel.statistics?.videoCount || "0"
    },
    uploadsPlaylistId: channel.contentDetails?.relatedPlaylists?.uploads || ""
  };
}
