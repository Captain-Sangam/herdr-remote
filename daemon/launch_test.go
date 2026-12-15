package main

import (
	"encoding/json"
	"net/http"
	"strings"
	"testing"
	"time"
)

const launchLsJSON = `{"spaces":[
 {"id":"sp1","name":"Niti","folder":"/code/niti","machine":null,"active":true,"tabs":[]},
 {"id":"sp2","name":"Remote","folder":"/srv/x","machine":"vps","active":false,"tabs":[]},
 {"id":"sp3","name":"Bare","folder":"","machine":null,"active":false,"tabs":[]}
],"recent":[{"name":"Tools","folder":"/code/tools"}]}`

func setupLaunch(t *testing.T) *actFixture {
	t.Helper()
	f := setupActions(t)
	f.d.f.write("herdr-app-ls.json", launchLsJSON)
	f.d.f.write("herdr-app-do.json", `{"ok":true}`)
	return f
}

// dos returns the JSON object of each `herdr-app do` call, after its verb.
func (f *actFixture) dos(t *testing.T) []string {
	t.Helper()
	var out []string
	for _, c := range f.d.f.calls() {
		if len(c) > 0 && c[0] == "do" {
			if len(c) != 3 {
				t.Fatalf("do argv %v", c)
			}
			out = append(out, c[1]+" "+c[2])
		}
	}
	return out
}

func TestLaunchSendsFixedArgv(t *testing.T) {
	f := setupLaunch(t)
	for _, c := range []struct {
		path string
		body map[string]any
		want string
	}{
		{"/v1/spaces/sp1/tabs", map[string]any{"agent": "claude"}, `tab.new {"argv":["claude"],"focus":false,"folder":"/code/niti","space":"sp1"}`},
		{"/v1/spaces/sp1/tabs", map[string]any{"agent": "codex", "message": " Fix the build\x07 "}, `tab.new {"argv":["codex","--no-daemon","--"],"focus":false,"folder":"/code/niti","space":"sp1","task":"Fix the build"}`},
		{"/v1/spaces", map[string]any{"agent": "claude", "folder": "/code/tools", "message": "Look at a -b flag"}, `space.new {"argv":["claude","--"],"focus":false,"folder":"/code/tools","machine":"","task":"Look at a -b flag"}`},
		{"/v1/spaces", map[string]any{"agent": "codex", "folder": "/code/tools", "message": "  "}, `space.new {"argv":["codex","--no-daemon"],"focus":false,"folder":"/code/tools","machine":""}`},
	} {
		before := len(f.dos(t))
		c.body["request_id"] = uuid7(time.Now())
		if st, res := f.post(t, c.path, c.body, 0); st != 200 || res["result"] != "started" {
			t.Fatalf("%s: %d %v", c.path, st, res)
		}
		if got := f.dos(t); len(got) != before+1 || got[before] != c.want {
			t.Fatalf("%s: %v", c.path, got)
		}
	}
	a := f.audit(t)
	if !strings.Contains(a, `"action":"launch"`) || !strings.Contains(a, `"decision":"tab.new:codex"`) || strings.Contains(a, "Fix the build") || strings.Contains(a, "/code/") {
		t.Fatalf("audit: %s", a)
	}
}

func TestLaunchRefusals(t *testing.T) {
	f := setupLaunch(t)
	for _, c := range []struct {
		name, path string
		body       map[string]any
		status     int
	}{
		{"unknown agent", "/v1/spaces/sp1/tabs", map[string]any{"agent": "zsh"}, 400},
		{"argv from the phone", "/v1/spaces/sp1/tabs", map[string]any{"agent": "claude --dangerously-skip-permissions"}, 400},
		{"no folder", "/v1/spaces", map[string]any{"agent": "claude"}, 400},
		{"too long", "/v1/spaces/sp1/tabs", map[string]any{"agent": "claude", "message": strings.Repeat("x", messageLimit+1)}, 400},
		{"leading dash", "/v1/spaces/sp1/tabs", map[string]any{"agent": "claude", "message": "--dangerously-skip-permissions"}, 400},
		{"blank then a dash", "/v1/spaces", map[string]any{"agent": "codex", "folder": "/code/tools", "message": " \n\t-p hi"}, 400},
		{"space not in ls", "/v1/spaces/sp9/tabs", map[string]any{"agent": "claude"}, 404},
		{"remote space", "/v1/spaces/sp2/tabs", map[string]any{"agent": "claude"}, 409},
		{"space without a folder", "/v1/spaces/sp3/tabs", map[string]any{"agent": "claude"}, 409},
		{"folder not recent", "/v1/spaces", map[string]any{"agent": "claude", "folder": "/etc"}, 409},
		{"a space's folder is not recent", "/v1/spaces", map[string]any{"agent": "claude", "folder": "/code/niti"}, 409},
	} {
		c.body["request_id"] = uuid7(time.Now())
		if st, res := f.post(t, c.path, c.body, 0); st != c.status {
			t.Errorf("%s: %d %v", c.name, st, res)
		}
	}
	if got := f.dos(t); len(got) != 0 {
		t.Fatalf("refusals ran %v", got)
	}
	// Herdr.app closed: nothing runs.
	f.d.f.remove("herdr-app-ls.json")
	if st, _ := f.post(t, "/v1/spaces/sp1/tabs", map[string]any{"request_id": uuid7(time.Now()), "agent": "claude"}, 0); st != http.StatusServiceUnavailable {
		t.Fatalf("closed: %d", st)
	}
}

func TestLaunchRetryMakesOneTab(t *testing.T) {
	f := setupLaunch(t)
	id := uuid7(time.Now())
	body := map[string]any{"request_id": id, "agent": "claude"}
	for i := 0; i < 2; i++ {
		if st, res := f.post(t, "/v1/spaces/sp1/tabs", body, 0); st != 200 || res["result"] != "started" {
			t.Fatalf("%d %v", st, res)
		}
	}
	// After a restart, the audit log restores the request id.
	f.restart(t)
	if st, res := f.post(t, "/v1/spaces/sp1/tabs", body, 0); st != 200 || res["result"] != "started" {
		t.Fatalf("after restart: %d %v", st, res)
	}
	// A crash between the dispatching line and the result: the retry is unknown, not a second tab.
	crashed := uuid7(time.Now())
	if err := f.d.audit.write(auditLine{Action: "launch", State: "dispatching", DeviceID: f.dev.ID, RequestID: crashed, Decision: "tab.new:claude"}); err != nil {
		t.Fatal(err)
	}
	f.restart(t)
	if st, res := f.post(t, "/v1/spaces/sp1/tabs", map[string]any{"request_id": crashed, "agent": "claude"}, 0); st != 200 || res["result"] != "outcome_unknown" {
		t.Fatalf("crashed: %d %v", st, res)
	}
	if got := f.dos(t); len(got) != 1 {
		t.Fatalf("do calls %v", got)
	}
}

func TestRecentList(t *testing.T) {
	f := setupLaunch(t)
	st, b := f.d.get(t, &f.cert, "/v1/recent")
	var got []recentFolder
	json.Unmarshal(b, &got)
	if st != 200 || len(got) != 1 || got[0] != (recentFolder{"Tools", "/code/tools"}) {
		t.Fatalf("%d %s", st, b)
	}
}
