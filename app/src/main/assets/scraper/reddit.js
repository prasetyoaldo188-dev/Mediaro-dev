function scrape(url) {
  var UA = 'Mozilla/5.0 (Linux; Android 14) UniversalDownloader/1.0';

  function fetchJson(jsonUrl) {
    return nativeFetch(jsonUrl, {
      'User-Agent': UA,
      'Accept': 'application/json'
    });
  }

  function isHtmlBody(body) {
    return (body || '').replace(/^\s+/, '').indexOf('<') === 0;
  }

  function tryParseJson(resp) {
    if (!resp || resp.status !== 200) return null;
    if (isHtmlBody(resp.body)) return null;
    try { return JSON.parse(resp.body); } catch (e) { return null; }
  }

  var target = url;

  if (target.indexOf('/s/') !== -1) {
    var shortResp = nativeFetch(target, {'User-Agent': UA});
    if (shortResp.status === 200) {
      if (shortResp.finalUrl && shortResp.finalUrl !== target && shortResp.finalUrl.indexOf('/s/') === -1) {
        target = shortResp.finalUrl;
      } else {
        var html = shortResp.body || '';
        var m1 = html.match(/<link[^>]*rel=["']canonical["'][^>]*href=["']([^"']+)["']/i);
        var m2 = m1 || html.match(/<meta[^>]*property=["']og:url["'][^>]*content=["']([^"']+)["']/i);
        var m3 = m2 || html.match(/(https?:\/\/[^"'\s<>]*reddit\.com\/r\/[^"'\s<>]*\/comments\/[a-z0-9]+[^"'\s<>]*)/i);
        if (m3) {
          target = m3[1];
        }
      }
    }
  }

  var jsonUrl = target;
  if (jsonUrl.indexOf('.json') === -1) {
    jsonUrl = jsonUrl.replace(/\/$/, '') + '.json';
  }
  var resp = fetchJson(jsonUrl);
  var jsonData = tryParseJson(resp);

  if (!jsonData && url.indexOf('/s/') !== -1) {
    var directJsonUrl = url.replace(/\/$/, '') + '.json';
    var resp2 = fetchJson(directJsonUrl);
    jsonData = tryParseJson(resp2);
    if (jsonData) resp = resp2;
  }

  if (!jsonData) {
    if (resp && resp.status !== 200) {
      return JSON.stringify({status: 'error', reason: 'HTTP ' + resp.status});
    }
    if (resp && isHtmlBody(resp.body)) {
      return JSON.stringify({status: 'error', reason: 'Reddit returned HTML instead of JSON. Use full post URL.'});
    }
    return JSON.stringify({status: 'error', reason: 'parse error: invalid JSON'});
  }

  try {
    if (!jsonData[0] || !jsonData[0].data || !jsonData[0].data.children || !jsonData[0].data.children[0]) {
      return JSON.stringify({status: 'error', reason: 'Invalid Reddit JSON structure'});
    }
    var post = jsonData[0].data.children[0].data;

    if ((!post.media && !post.url) && post.crosspost_parent_list && post.crosspost_parent_list.length > 0) {
      post = post.crosspost_parent_list[0];
    }

    var items = [];

    if (post.post_hint === 'image' && post.url) {
      items.push({ url: post.url, type: 'image', quality: 'hd', mimeType: 'image/jpeg' });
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
        var meta = post.media_metadata[ids[i]];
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
      items.push({ url: previewUrl, type: 'image', quality: 'hd', mimeType: 'image/jpeg' });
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
