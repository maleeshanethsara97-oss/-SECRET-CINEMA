from flask import Blueprint, jsonify, current_app
from .discover import tmdb_request

details = Blueprint("details", __name__, url_prefix="/api/details")

@details.get("/<media_type>/<int:tmdb_id>")
def content_details(media_type, tmdb_id):
    if media_type not in ("movie", "tv"):
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(
        f"{media_type}/{tmdb_id}",
        {"append_to_response": "credits,videos,recommendations,similar,watch/providers"}
    )
    return error or jsonify(data)

@details.get("/<media_type>/<int:tmdb_id>/season/<int:season_number>")
def season_details(media_type, tmdb_id, season_number):
    if media_type != "tv":
        return jsonify({"error": "Seasons are available for TV series only"}), 400

    data, error = tmdb_request(f"tv/{tmdb_id}/season/{season_number}")
    return error or jsonify(data)

@details.get("/<media_type>/<int:tmdb_id>/watch")
def watch_providers(media_type, tmdb_id):
    if media_type not in ("movie", "tv"):
        return jsonify({"error": "Type must be movie or tv"}), 400

    data, error = tmdb_request(f"{media_type}/{tmdb_id}/watch/providers")
    if error:
        return error

    sri_lanka = data.get("results", {}).get("LK", {})
    return jsonify({
        "region": "LK",
        "availability": sri_lanka,
        "message": (
            "Official provider availability from TMDB"
            if sri_lanka else
            "No Sri Lanka provider information currently available"
        )
    })
