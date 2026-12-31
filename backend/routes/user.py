from datetime import datetime, timezone
from flask import Blueprint, request, jsonify
from flask_login import login_required, current_user
from ..extensions import db
from ..models import WatchlistItem, ViewHistory

user = Blueprint("user", __name__, url_prefix="/api/user")

def valid_item(data):
    try:
        tmdb_id = int(data.get("tmdb_id"))
    except (ValueError, TypeError):
        return None

    media_type = data.get("media_type")
    title = str(data.get("title", "")).strip()

    if tmdb_id <= 0 or media_type not in ("movie", "tv") or not title or len(title) > 250:
        return None

    return {
        "tmdb_id": tmdb_id,
        "media_type": media_type,
        "title": title,
        "poster_path": data.get("poster_path")
    }

@user.get("/watchlist")
@login_required
def get_watchlist():
    items = WatchlistItem.query.filter_by(
        user_id=current_user.id
    ).order_by(WatchlistItem.created_at.desc()).all()
    return jsonify({"items": [x.to_dict() for x in items]})

@user.post("/watchlist")
@login_required
def add_watchlist():
    data = valid_item(request.get_json(silent=True) or {})
    if not data:
        return jsonify({"error": "Invalid content details"}), 400

    existing = WatchlistItem.query.filter_by(
        user_id=current_user.id,
        tmdb_id=data["tmdb_id"],
        media_type=data["media_type"]
    ).first()

    if existing:
        return jsonify({"message": "Already in watchlist", "item": existing.to_dict()})

    item = WatchlistItem(user_id=current_user.id, **data)
    db.session.add(item)
    db.session.commit()
    return jsonify({"message": "Added to watchlist", "item": item.to_dict()}), 201

@user.delete("/watchlist/<int:tmdb_id>")
@login_required
def remove_watchlist(tmdb_id):
    media_type = request.args.get("type")
    if media_type not in ("movie", "tv"):
        return jsonify({"error": "Type must be movie or tv"}), 400

    item = WatchlistItem.query.filter_by(
        user_id=current_user.id,
        tmdb_id=tmdb_id,
        media_type=media_type
    ).first()

    if not item:
        return jsonify({"error": "Watchlist item not found"}), 404

    db.session.delete(item)
    db.session.commit()
    return jsonify({"message": "Removed from watchlist"})

@user.get("/history")
@login_required
def get_history():
    items = ViewHistory.query.filter_by(
        user_id=current_user.id
    ).order_by(ViewHistory.viewed_at.desc()).limit(50).all()
    return jsonify({"items": [x.to_dict() for x in items]})

@user.post("/history")
@login_required
def add_history():
    data = valid_item(request.get_json(silent=True) or {})
    if not data:
        return jsonify({"error": "Invalid content details"}), 400

    item = ViewHistory.query.filter_by(
        user_id=current_user.id,
        tmdb_id=data["tmdb_id"],
        media_type=data["media_type"]
    ).first()

    if item:
        item.title = data["title"]
        item.poster_path = data["poster_path"]
        item.viewed_at = datetime.now(timezone.utc)
    else:
        item = ViewHistory(user_id=current_user.id, **data)
        db.session.add(item)

    db.session.commit()
    return jsonify({"message": "Viewing history updated"})
