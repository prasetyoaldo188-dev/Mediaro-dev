function scrape(url) {
  var jsonUrl = url;
  if (jsonUrl.indexOf('.json') === -1) {
    jsonUrl = jsonUrl.replace(/\/$/, '') + '.json';
  }

  var resp = nativeFetch(jsonUrl, {
    'User-Agent': 'Mozilla/5.0 (Linux; Android 14) UniversalDownloader/1.0'
  });

  if (resp.status !== 200) {
    return JSON.stringify({status: 'error', reason: 'HTTP ' + resp.status});
  }

  try {
    var data = JSON.parse(resp.body);
    var post = data[0].data.children[0].data;
    var items = [];

    if (post.post_hint === 'image' && post.url) {
      items.push({
        url: post.url,
        type: 'image',
        quality: 'hd',
        mimeType: 'image/jpeg'
      });
    }

    if (post.is_video && post.media && post.media.reddit_video) {
      var video = post.media.reddit_video;
      items.push({
        url: video.fallback_url,
        type: 'video',
        quality: video.height ? (video.height + 'p') : 'hd',
        mimeType: 'video/mp4'
      });
    }

    if (post.is_gallery && post.media_metadata) {
      var ids = Object.keys(post.media_metadata);
      for (var i = 0; i < ids.length; i++) {
        var id = ids[i];
        var meta = post.media_metadata[id];
        if (meta.status === 'valid' && meta.s && meta.s.u) {
          items.push({
            url: meta.s.u,
            type: 'image',
            quality: 'hd',
            mimeType: meta.m ? meta.m : 'image/jpeg'
          });
        }
      }
    }

    if (items.length === 0 && post.preview && post.preview.images && post.preview.images.length > 0) {
      var previewUrl = post.preview.images[0].source.url.replace(/&amp;/g, '&');
      items.push({
        url: previewUrl,
        type: 'image',
        quality: 'hd',
        mimeType: 'image/jpeg'
      });
    }

    if (items.length === 0) {
      return JSON.stringify({status: 'error', reason: 'no media found'});
    }

    var thumbnail = null;
    if (post.thumbnail && post.thumbnail.indexOf('http') === 0) {
      thumbnail = post.thumbnail;
    }

    return JSON.stringify({
      status: 'ok',
      title: post.title || 'Reddit Post',
      thumbnail: thumbnail,
      downloads: items
    });
  } catch (e) {
    return JSON.stringify({status: 'error', reason: 'parse error: ' + e.message});
  }
}
