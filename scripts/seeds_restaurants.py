#!/usr/bin/env python3
"""Ajoute des restaurants, categories et plats via l'API FoodExpress (passe par la gateway).

Idempotent : un restaurant, une categorie ou un plat deja present (meme nom) est ignore.
Les restaurants sont crees au nom du compte utilise (role RESTAURANT ou ADMIN).

Usage :
  python3 seed_restaurants.py                       # compte resto1 de demonstration
  python3 seed_restaurants.py --email x@y.z --password ...
  python3 seed_restaurants.py --dry-run             # affiche le plan sans appeler l'API
"""
import argparse
import json
import sys
import urllib.error
import urllib.request
from pathlib import Path


def call(base, method, path, body=None, token=None):
    headers = {"Content-Type": "application/json"} if body is not None else {}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(base + path, method=method, headers=headers,
                                 data=json.dumps(body).encode() if body is not None else None)
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            text = r.read().decode()
            return json.loads(text) if text else None
    except urllib.error.HTTPError as e:
        sys.exit(f"Erreur {e.code} sur {method} {path} : {e.read().decode()[:300]}")
    except urllib.error.URLError as e:
        sys.exit(f"API injoignable ({base}) : {e.reason}. Les conteneurs sont-ils demarres ?")


def main():
    here = Path(__file__).parent
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--base-url", default="http://localhost:8080")
    ap.add_argument("--email", default="resto1@foodexpress.test")
    ap.add_argument("--password", default="password")
    ap.add_argument("--file", default=str(here / "menus.json"))
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    data = json.loads(Path(a.file).read_text(encoding="utf-8"))

    if a.dry_run:
        for r in data:
            n = sum(len(c["dishes"]) for c in r["categories"])
            print(f"[plan] {r['name']} : {len(r['categories'])} categories, {n} plats")
        return

    token = call(a.base_url, "POST", "/api/auth/login", {"email": a.email, "password": a.password})["accessToken"]
    mine = {r["name"].lower(): r["id"] for r in call(a.base_url, "GET", "/api/restaurants/mine", token=token)}

    created = {"restaurants": 0, "categories": 0, "dishes": 0}
    for r in data:
        rid = mine.get(r["name"].lower())
        if rid is None:
            rid = call(a.base_url, "POST", "/api/restaurants", {k: r[k] for k in ("name", "description", "address")}, token)["id"]
            created["restaurants"] += 1
            print(f"+ restaurant {r['name']} (id {rid})")
        else:
            print(f"= restaurant {r['name']} deja present (id {rid})")

        detail = call(a.base_url, "GET", f"/api/restaurants/{rid}", token=token)
        cats = {c["name"].lower(): c["id"] for c in detail["categories"]}
        dishes = {d["name"].lower() for d in detail["dishes"]}
        if not r["categories"]:
            print("  ! menu vide : a completer dans menus.json puis relancer")
        for c in r["categories"]:
            cid = cats.get(c["name"].lower())
            if cid is None:
                cid = call(a.base_url, "POST", f"/api/restaurants/{rid}/categories", {"name": c["name"]}, token)["id"]
                created["categories"] += 1
            for d in c["dishes"]:
                if d["name"].lower() in dishes:
                    continue
                call(a.base_url, "POST", f"/api/restaurants/{rid}/dishes",
                     {"name": d["name"], "description": d.get("description"), "price": d["price"], "categoryId": cid}, token)
                created["dishes"] += 1
    print("Termine :", created)


if __name__ == "__main__":
    main()
