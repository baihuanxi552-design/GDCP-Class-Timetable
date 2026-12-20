import SwiftUI
import WebKit

enum SchoolPage {
    static let home = URL(string: "https://jw.gdcp.edu.cn/jsxsd/")!
    static let timetable = URL(string: "https://jw.gdcp.edu.cn/jsxsd/xskb/xskb_list.do?xnxq01id=\(Term.id)")!

    static func allows(_ url: URL?, forImport: Bool = false) -> Bool {
        guard let url, url.scheme?.lowercased() == "https", let host = url.host?.lowercased(),
              url.user == nil, url.password == nil, url.port == nil || url.port == 443 else { return false }
        return host == "jw.gdcp.edu.cn" || (!forImport && host == "cas.gdcp.edu.cn")
    }

    @MainActor
    static func read(_ web: WKWebView) async throws -> Transfer {
        guard allows(web.url, forImport: true), !web.isLoading else {
            throw ScheduleError("请先完成登录，等教务课表页面加载完毕。")
        }
        guard let script = Bundle.main.url(forResource: "jw-parser", withExtension: "js") else {
            throw ScheduleError("找不到课表解析文件。")
        }
        let parser = try String(contentsOf: script, encoding: .utf8)
        // The isolated content world shares the DOM but not page-defined JavaScript variables.
        let code = """
        if (location.origin !== 'https://jw.gdcp.edu.cn') return null;
        \(parser)
        return JSON.stringify(await globalThis.GDCPParser.collect(document));
        """
        let value = try await web.callAsyncJavaScript(code, arguments: [:], in: nil, contentWorld: .defaultClient)
        guard let text = value as? String, allows(web.url, forImport: true) else {
            throw ScheduleError("请返回学校个人课表页面重试。")
        }
        let result = try Transfer.parse(Data(text.utf8))
        guard case .personal = result else { throw ScheduleError("未识别到教务课表。") }
        return result
    }
}

@MainActor
private final class SchoolSession: NSObject, ObservableObject, WKNavigationDelegate {
    let web: WKWebView
    @Published var host = ""
    @Published var status = "请登录学校教务系统，进入个人课表后点“读取课表”。"
    @Published var reading = false
    @Published var loading = true
    private var task: Task<Void, Never>?

    override init() {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .nonPersistent()
        web = WKWebView(frame: .zero, configuration: config)
        super.init()
        web.navigationDelegate = self
        open(SchoolPage.home)
    }

    func open(_ url: URL) {
        web.load(URLRequest(url: url))
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                 decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        if action.targetFrame?.isMainFrame == false, action.request.url?.absoluteString == "about:blank" {
            decisionHandler(.allow)
        } else if !SchoolPage.allows(action.request.url) {
            decisionHandler(.cancel)
            if action.targetFrame?.isMainFrame != false { status = "此链接不属于学校教务或认证站点，已取消跳转。" }
        } else if action.targetFrame == nil {
            decisionHandler(.cancel)
            webView.load(action.request)
        } else {
            decisionHandler(.allow)
        }
    }

    func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
        loading = true
        host = webView.url?.host ?? ""
    }

    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
        loading = false
        host = webView.url?.host ?? ""
        status = "登录后打开“个人课表”，选择本学期全部教学周，再读取课表。"
    }

    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
        guard (error as NSError).code != NSURLErrorCancelled else { return }
        loading = false
        status = "无法载入教务页面。请检查网络后点“登录页”重试。"
    }

    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
        self.webView(webView, didFailProvisionalNavigation: navigation, withError: error)
    }

    func read(_ completion: @escaping (Transfer) -> Void) {
        reading = true
        task = Task { [weak self] in
            guard let self else { return }
            defer { reading = false }
            do {
                let result = try await SchoolPage.read(web)
                if !Task.isCancelled { completion(result) }
            } catch {
                status = (error as? ScheduleError)?.errorDescription ??
                    "未读到完整课表。请确认已登录，并切换到 2026–2027 第一学期的全部教学周。"
            }
        }
    }

    func close() {
        task?.cancel()
        web.stopLoading()
        web.navigationDelegate = nil
    }
}

private struct SchoolWebView: UIViewRepresentable {
    let web: WKWebView
    func makeUIView(context: Context) -> WKWebView { web }
    func updateUIView(_ uiView: WKWebView, context: Context) {}
}

struct SchoolBrowser: View {
    @Environment(\.dismiss) private var dismiss
    @StateObject private var session = SchoolSession()
    let imported: (Transfer) -> Void

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                if session.loading || session.reading { ProgressView().progressViewStyle(.linear) }
                Text(session.status)
                    .font(.footnote).foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading).padding(12)
                SchoolWebView(web: session.web)
                HStack {
                    Button("登录页") { session.open(SchoolPage.home) }
                    Spacer()
                    Button("个人课表") { session.open(SchoolPage.timetable) }
                    Spacer()
                    Button("读取课表") { session.read(imported) }
                        .buttonStyle(.borderedProminent).disabled(session.loading)
                }
                .disabled(session.reading)
                .padding(.horizontal).padding(.vertical, 10)
            }
            .navigationTitle(session.host.isEmpty ? "教务系统" : session.host)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("关闭") { dismiss() } }
            }
        }
        .onDisappear { session.close() }
    }
}
