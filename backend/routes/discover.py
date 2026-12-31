import requests
from flask import Blueprint, jsonify, request, current_app

discover = Blueprint("discover", __name__, url_prefix="/api/discover")

ALLOWED_TYPES = ("movie", "tv")

def tmdb_request(path, params=None):
    api_key = current_app.config.get("TMDB_API_KEY")
    if not api_key:
        return None, (jsonify({
            "error": "TMDB API key not configured",
            "message": "Add your TMDB API key to the .env file"
        }), 503)

    query = dict(params or {})
    query["api_key"] = api_key

    try:
        response = requests.get(
            f"{current_app.config['TMDB_BASE_URL']}/{path}",
            params=query,
            timeout=15
        )
        response.raise_for_status()
        return response.json(), None
    except requests.RequestException:
        return None, (jsonify({
            "error": "TMDB service unavailable",
            "message": "Please try again later"
        }), 502)

@discover.get("/status")
def status():
    return jsonify({
        "provider": "TMDB",
        "configured": bool(current_app.config.get("TMDB_API_KEY")),
        "supported_types": list(ALLOWED_TYPES)
    })

@discover.get("/trending/<media_type>")
def trending(media_type):
    if media_type not in ALLOWED_TYPES:
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(f"trending/{media_type}/week")
    return error or jsonify(data)

@discover.get("/popular/<media_type>")
def popular(media_type):
    if media_type not in ALLOWED_TYPES:
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(f"{media_type}/popular")
    return error or jsonify(data)

@discover.get("/top-rated/<media_type>")
def top_rated(media_type):
    if media_type not in ALLOWED_TYPES:
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(f"{media_type}/top_rated")
    return error or jsonify(data)

@discover.get("/search")
def search():
    query = request.args.get("q", "").strip()
    media_type = request.args.get("type", "multi")

    if not query:
        return jsonify({"error": "Search query is required"}), 400

    if media_type not in ("movie", "tv", "multi"):
        return jsonify({"error": "Type must be movie, tv or multi"}), 400

    data, error = tmdb_request(
        f"search/{media_type}",
        {"query": query, "include_adult": "false"}
    )
    return error or jsonify(data)

@discover.get("/details/<media_type>/<int:tmdb_id>")
def details(media_type, tmdb_id):
    if media_type not in ALLOWED_TYPES:
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(
        f"{media_type}/{tmdb_id}",
        {"append_to_response": "credits,videos,recommendations,similar"}
    )
    return error or jsonify(data)

@discover.get("/genres/<media_type>")
def genres(media_type):
    if media_type not in ALLOWED_TYPES:
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(f"genre/{media_type}/list")
    return error or jsonify(data)
