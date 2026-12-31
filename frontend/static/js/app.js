const $ = id => document.getElementById(id);
const imageBase = "https://image.tmdb.org/t/p/w500";
let registerMode = false;
let currentUser = null;

async function api(url, options={}) {
  const response = await fetch(url, {
    credentials:"same-origin",
    headers:{"Content-Type":"application/json", ...(options.headers||{})},
    ...options
  });
  const data = await response.json().catch(()=>({}));
  if(!response.ok) throw new Error(data.error || "Request failed");
  return data;
}

function safeImage(path) {
  if(!path) return "";
  return path.startsWith("http") ? path : imageBase + path;
}

function card(item) {
  const title = item.title || item.name || "Untitled";
  const date = item.release_date || item.first_air_date || "";
  const type = item.media_type || (item.first_air_date ? "tv" : "movie");
  const poster = safeImage(item.poster_path);
  return `<article class="movie-card" onclick="showDetails('${type}',${Number(item.id)})">
    <img src="${poster}" alt="" loading="lazy" onerror="this.style.visibility='hidden'">
    <h3>${escapeHtml(title)}</h3>
    <p>${escapeHtml(date.slice(0,4))} ${item.vote_average ? " · ★ "+Number(item.vote_average).toFixed(1) : ""}</p>
  </article>`;
}

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
}

async function loadList(endpoint, target) {
  try {
    const data = await api(endpoint);
    $(target).innerHTML = (data.results || []).slice(0,18).map(card).join("") || "<p class='muted'>No titles found.</p>";
  } catch(e) {
    $(target).innerHTML = `<p class="muted">${escapeHtml(e.message)}. Configure your TMDB API key.</p>`;
  }
}

function loadHome() {
  $("details").classList.add("hidden");
  $("auth").classList.add("hidden");
  $("admin").classList.add("hidden");
  $("home").classList.remove("hidden");
  $("movies").classList.remove("hidden");
  $("series").classList.remove("hidden");
  $("search").classList.remove("hidden");
  loadList("/api/discover/trending/movie","trendingMovies");
  loadList("/api/discover/popular/movie","popularMovies");
  loadList("/api/discover/trending/tv","trendingTV");
}

async function showDetails(type,id) {
  document.querySelectorAll("main > section").forEach(s=>s.classList.add("hidden"));
  $("details").classList.remove("hidden");
  $("detailContent").innerHTML = "<p class='muted'>Loading details...</p>";
  try {
    const d = await api(`/api/details/${type}/${id}`);
    const title = d.title || d.name || "Untitled";
    const poster = safeImage(d.poster_path);
    const backdrop = safeImage(d.backdrop_path);
    const date = d.release_date || d.first_air_date || "";
    const cast = (d.credits?.cast || []).slice(0,8).map(x=>escapeHtml(x.name)).join(", ");
    const trailer = (d.videos?.results || []).find(x=>x.site==="YouTube" && x.type==="Trailer");
    const provider = d["watch/providers"]?.results?.LK;
    $("detailContent").innerHTML = `
      <div class="detail-hero" style="--detail-bg:url('${backdrop}')">
        <div class="detail-layout">
          <img src="${poster}" alt="${escapeHtml(title)}">
          <div><span class="eyebrow">${type==="movie"?"MOVIE":"TV SERIES"}</span>
          <h2>${escapeHtml(title)}</h2>
          <p class="muted">${escapeHtml(date)} · ★ ${Number(d.vote_average||0).toFixed(1)}/10</p>
          <p class="detail-copy">${escapeHtml(d.overview || "No description available.")}</p>
          <p><b>Cast:</b> ${cast || "Not available"}</p>
          <div class="detail-actions">
          ${trailer?`<a class="primary" target="_blank" rel="noopener" href="https://www.youtube.com/watch?v=${encodeURIComponent(trailer.key)}">Watch Trailer</a>`:""}
          ${provider?.link?`<a class="outline" target="_blank" rel="noopener" href="${provider.link}">Official Watch Options</a>`:""}
          </div></div>
        </div>
      </div>
      <div class="section-heading"><h2>Similar titles</h2></div>
      <div class="movie-grid">${(d.recommendations?.results||d.similar?.results||[]).slice(0,12).map(x=>card({...x,media_type:type})).join("")}</div>`;
  } catch(e) {
    $("detailContent").innerHTML = `<p class="muted">${escapeHtml(e.message)}</p>`;
  }
  window.location.hash="details";
}

function goHome() {
  window.location.hash="home";
  loadHome();
}

function showAuth() {
  document.querySelectorAll("main > section").forEach(s=>s.classList.add("hidden"));
  $("auth").classList.remove("hidden");
  window.location.hash="auth";
}

function toggleAuthMode() {
  registerMode=!registerMode;
  $("authTitle").textContent=registerMode?"Create account":"Login";
  $("authUsername").classList.toggle("hidden",!registerMode);
  $("authUsername").required=registerMode;
  $("authPassword").autocomplete=registerMode?"new-password":"current-password";
  $("authSubmit").textContent=registerMode?"Register":"Login";
  $("authToggle").textContent=registerMode?"Already have an account? Login":"Create an account";
  $("authMessage").textContent="";
}

$("authForm").addEventListener("submit",async e=>{
  e.preventDefault();
  const body={email:$("authEmail").value,password:$("authPassword").value};
  if(registerMode) body.username=$("authUsername").value;
  try {
    const data=await api(registerMode?"/api/auth/register":"/api/auth/login",{method:"POST",body:JSON.stringify(body)});
    currentUser=data.user;
    updateAccount();
    $("authMessage").textContent=data.message;
    setTimeout(goHome,700);
  } catch(err) {$("authMessage").textContent=err.message;}
});

function updateAccount() {
  $("accountButton").classList.toggle("hidden",!!currentUser);
  $("logoutButton").classList.toggle("hidden",!currentUser);
  $("adminLink").classList.toggle("hidden",currentUser?.role!=="admin");
}

async function logout() {
  try {await api("/api/auth/logout",{method:"POST"});} catch(e){}
  currentUser=null;
  updateAccount();
  goHome();
}

$("searchForm").addEventListener("submit",async e=>{
  e.preventDefault();
  const q=$("searchInput").value.trim();
  const type=$("searchType").value;
  $("searchResults").innerHTML="<p class='muted'>Searching...</p>";
  try {
    const data=await api(`/api/discover/search?q=${encodeURIComponent(q)}&type=${type}`);
    $("searchResults").innerHTML=(data.results||[]).filter(x=>x.media_type!=="person").map(card).join("")||"<p class='muted'>No results found.</p>";
  } catch(err) {$("searchResults").textContent=err.message;}
});

async function openAdmin() {
  if(currentUser?.role!=="admin"){showAuth();return;}
  document.querySelectorAll("main > section").forEach(s=>s.classList.add("hidden"));
  $("admin").classList.remove("hidden");
  window.location.hash="admin";
  try {
    const data=await api("/api/admin/catalog");
    $("adminCatalog").innerHTML=(data.items||[]).map(x=>`<div class="catalog-row"><span>${escapeHtml(x.title)} (${x.media_type})</span><span>${x.featured?"★ Featured":""}</span></div>`).join("")||"<p class='muted'>No catalog items yet.</p>";
  } catch(e) {$("adminCatalog").textContent=e.message;}
}

$("adminForm").addEventListener("submit",async e=>{
  e.preventDefault();
  try {
    const body={
      title:$("contentTitle").value,
      media_type:$("contentType").value,
      overview:$("contentOverview").value,
      release_date:$("contentDate").value,
      poster_path:$("contentPoster").value,
      backdrop_path:$("contentBackdrop").value,
      rating:Number($("contentRating").value||0),
      featured:$("contentFeatured").checked
    };
    if($("contentTmdb").value) body.tmdb_id=Number($("contentTmdb").value);
    await api("/api/admin/catalog",{method:"POST",body:JSON.stringify(body)});
    $("adminMessage").textContent="Content added successfully.";
    $("adminForm").reset();
    openAdmin();
  } catch(err) {$("adminMessage").textContent=err.message;}
});

async function checkSession() {
  try {
    const data=await api("/api/auth/me");
    currentUser=data.user;
  } catch(e) {currentUser=null;}
  updateAccount();
}

function route() {
  if(location.hash==="#admin") openAdmin();
  else if(location.hash==="#auth") showAuth();
  else loadHome();
}
window.addEventListener("hashchange",route);
checkSession().then(route);
