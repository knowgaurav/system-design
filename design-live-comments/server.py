"""Optional localhost HTTP/SSE adapter. Run python3 server.py; try curl from README.

Intentionally a playground, NOT a production server: thread per connection,
no authentication, no rate limiting, and a debug endpoint exposing stored rows.
"""

import argparse
import json
import re
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlsplit

from comment_service import LiveComments
from gateway import ConnectionClosed, sse_frame


class Handler(BaseHTTPRequestHandler):
    app: LiveComments

    def reply(self, status: int, data: dict) -> None:
        body = json.dumps(data, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def route(self) -> None:
        url = urlsplit(self.path)
        params = {key: values[0] for key, values in parse_qs(url.query).items()}
        if self.command == "GET" and url.path == "/debug/state":
            self.reply(200, self.app.state())
            return
        match = re.fullmatch(r"/v1/streams/([a-zA-Z0-9_-]{1,80})/comments(/subscribe)?", url.path)
        if match is None:
            self.reply(404, {"error": "unknown endpoint; see README.md"})
            return
        stream_id, subscribe = match.groups()
        if self.command == "POST" and not subscribe:
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= 8192:
                raise ValueError("JSON body must be 1..8192 bytes")
            body = json.loads(self.rfile.read(length))
            if not isinstance(body, dict):
                raise ValueError("JSON body must be an object")
            accepted = self.app.service.post(
                stream_id, body.get("user_id"), body.get("username"),
                body.get("text"), body.get("client_message_id"),
            )
            self.reply(202, accepted)
        elif self.command == "GET" and subscribe:
            gateway = self.app.gateways.get(params.get("gateway", "us-1"))
            if gateway is None:
                raise ValueError("gateway must be us-1, us-2, or eu-1")
            raw_cursor = self.headers.get("Last-Event-ID", params.get("after"))
            viewer = gateway.connect(stream_id, None if raw_cursor is None else int(raw_cursor))
            try:
                self.connection.settimeout(5)  # A stuck socket must not retain a thread forever.
                self.send_response(200)
                self.send_header("Content-Type", "text/event-stream; charset=utf-8")
                self.send_header("Cache-Control", "no-cache")
                self.send_header("X-Accel-Buffering", "no")
                self.end_headers()
                self.wfile.write(b": connected\nretry: 1000\n\n")
                self.wfile.flush()
                while True:
                    try:
                        frame = sse_frame(viewer.next_batch(timeout=10))
                    except ConnectionClosed as error:
                        frame = "event: reconnect\ndata: " + json.dumps({"reason": str(error)}) + "\n\n"
                        self.wfile.write(frame.encode())
                        self.wfile.flush()
                        break
                    self.wfile.write(frame.encode())
                    self.wfile.flush()
            except OSError:
                pass  # Client disconnected or the bounded socket-write timeout expired.
            finally:
                gateway.disconnect(viewer)
        elif self.command == "GET":
            self.reply(200, self.app.service.playback(
                stream_id, float(params.get("start_time", "0")),
                float(params.get("duration", "180")), int(params.get("limit", "20")),
                int(params["pagination_token"]) if "pagination_token" in params else None,
            ))
        else:
            self.reply(405, {"error": "method not allowed"})

    def handle_request(self) -> None:
        try:
            self.route()
        except KeyError as error:
            self.reply(404, {"error": str(error)})
        except (ValueError, UnicodeError) as error:
            self.reply(400, {"error": str(error)})
        except OSError:
            pass

    do_GET = handle_request
    do_POST = handle_request


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--db", default="comments.db")
    parser.add_argument("--port", type=int, default=8080)
    args = parser.parse_args()
    app = LiveComments(args.db)
    app.store.create_stream("match-1")
    app.store.create_stream("concert-1")
    Handler.app = app
    server = ThreadingHTTPServer(("127.0.0.1", args.port), Handler)
    app.start_worker()
    print("Listening on http://127.0.0.1:{}; streams: match-1, concert-1".format(server.server_address[1]), flush=True)
    print("SQLite database:", args.db, "| Ctrl-C to stop", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        app.close()
        server.server_close()


if __name__ == "__main__":
    main()
