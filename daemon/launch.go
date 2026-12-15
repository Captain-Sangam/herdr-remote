package main

import (
	"context"
	"encoding/json"
	"net/http"
	"slices"
	"strings"
	"time"
	"unicode/utf8"
)

// Tabs and spaces from the phone (ADR 0031). The phone names only an agent kind, a space or a
// recent folder, and an optional first message. The daemon builds the program arguments.

// agentArgv holds the only two programs that a phone can start. herdr-app appends the task
// as one more argument, so a task goes after "--", where neither CLI reads options (ADR 0031).
var agentArgv = map[string][]string{
	"claude": {"claude"},
	"codex":  {"codex", "--no-daemon"},
}

const launchTimeout = 20 * time.Second

type recentFolder struct {
	Name   string `json:"name"`
	Folder string `json:"folder"`
}

type lsSpace struct {
	ID      string  `json:"id"`
	Folder  string  `json:"folder"`
	Machine *string `json:"machine"`
}

type launchLs struct {
	Spaces []lsSpace      `json:"spaces"`
	Recent []recentFolder `json:"recent"`
}

func (d *Daemon) readLs(ctx context.Context) (*launchLs, error) {
	out, err := d.r.herdrAppLs(ctx)
	if err != nil {
		return nil, err
	}
	var ls launchLs
	if err := json.Unmarshal(out, &ls); err != nil {
		return nil, err
	}
	return &ls, nil
}

func (d *Daemon) handleRecent(w http.ResponseWriter, r *http.Request) {
	ls, err := d.readLs(r.Context())
	if err != nil {
		apiError(w, 503, "herdr-app unavailable", "")
		return
	}
	if ls.Recent == nil {
		ls.Recent = []recentFolder{}
	}
	writeJSON(w, 200, ls.Recent)
}

func (d *Daemon) handleNewSpace(w http.ResponseWriter, r *http.Request) { d.launch(w, r, "") }

func (d *Daemon) handleNewTab(w http.ResponseWriter, r *http.Request) {
	d.launch(w, r, r.PathValue("id"))
}

// launch makes a tab that runs the agent in a local space, or with no space, a space in a
// recent folder. It has the request claim, the rate limit and the audit lines of a message,
// and no Mac-in-use guard: focus is false, so the Mac's view does not move.
func (d *Daemon) launch(w http.ResponseWriter, r *http.Request, space string) {
	var body struct {
		RequestID string `json:"request_id"`
		Agent     string `json:"agent"`
		Folder    string `json:"folder"` // a new space's folder
		Message   string `json:"message"`
	}
	if !readBody(w, r, &body) {
		return
	}
	argv, ok := agentArgv[body.Agent]
	if !ok || space == "" && body.Folder == "" {
		apiError(w, 400, "bad body", "")
		return
	}
	task := strings.TrimSpace(cleanMessage(body.Message))
	n := utf8.RuneCountInString(task)
	if n > messageLimit {
		apiError(w, 400, "text too long", "")
		return
	}
	// The task reaches the program as an argument: a leading dash would be an option.
	if strings.HasPrefix(task, "-") {
		apiError(w, 400, "a first message cannot start with -", "leading_dash")
		return
	}
	a := d.actions
	if !a.checkRequestID(w, body.RequestID) {
		return
	}
	dev := deviceOf(r)
	e, known := a.claim(body.RequestID)
	if known {
		if res := a.waitResult(r.Context(), e); res != nil {
			writeJSON(w, res.status, res.body)
		}
		return
	}
	if !a.allow(dev.ID) {
		a.release(body.RequestID, e)
		apiError(w, 429, "too many actions", "")
		return
	}
	refuse := func(status int, msg, reason string) {
		a.release(body.RequestID, e)
		if status == 409 {
			d.audit.write(auditLine{Action: "refusal", DeviceID: dev.ID, RequestID: body.RequestID, Result: reason})
		}
		apiError(w, status, msg, reason)
	}
	ls, err := d.readLs(r.Context())
	if err != nil {
		refuse(503, "herdr-app unavailable", "")
		return
	}
	// One JSON object from json.Marshal: phone text never becomes a flag.
	obj := map[string]any{"argv": argv, "focus": false}
	if task != "" {
		obj["argv"], obj["task"] = append(slices.Clone(argv), "--"), task
	}
	verb := "space.new"
	if space != "" {
		i := slices.IndexFunc(ls.Spaces, func(s lsSpace) bool { return s.ID == space })
		if i < 0 {
			refuse(404, "no such space", "")
			return
		}
		sp := ls.Spaces[i]
		if sp.Machine != nil && *sp.Machine != "" || sp.Folder == "" {
			refuse(409, "the space is remote or has no folder", "not_launchable")
			return
		}
		verb, obj["space"], obj["folder"] = "tab.new", sp.ID, sp.Folder
	} else {
		if !slices.ContainsFunc(ls.Recent, func(f recentFolder) bool { return f.Folder == body.Folder }) {
			refuse(409, "the folder is not in Herdr's recent list", "not_launchable")
			return
		}
		obj["folder"], obj["machine"] = body.Folder, ""
	}
	var length *int
	if n > 0 {
		length = &n
	}
	// The kind and the agent only, never the folder or the message.
	if err := d.audit.write(auditLine{Action: "launch", State: "dispatching", DeviceID: dev.ID, RequestID: body.RequestID, Decision: verb + ":" + body.Agent, Length: length}); err != nil {
		a.release(body.RequestID, e)
		apiError(w, 503, "audit write failed", "")
		return
	}
	b, _ := json.Marshal(obj)
	// From here on the phone may give up, but the tab and the result still land.
	ctx, cancel := context.WithTimeout(context.Background(), launchTimeout)
	defer cancel()
	result := "started"
	if _, err := d.r.herdrAppNew(ctx, verb, b); err != nil {
		result = "outcome_unknown"
	}
	d.audit.write(auditLine{Action: "launch", State: "result", DeviceID: dev.ID, RequestID: body.RequestID, Result: result})
	out := map[string]any{"result": result}
	a.finish(e, 200, out)
	writeJSON(w, 200, out)
}
