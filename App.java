import com.sun.net.httpserver.HttpServer; // Java標準の簡易Webサーバーを使います。
import java.net.InetSocketAddress; // 待ち受けるポート番号を指定するために使います。
import java.net.URLDecoder; // URLで変換された文字を元に戻すために使います。
import java.nio.charset.StandardCharsets; // UTF-8で文字を扱うために使います。
import java.util.ArrayList; // Todoを順番に入れる一覧を作るために使います。
import java.util.List; // Todoの一覧を扱うために使います。

public class App { // このプログラムのクラス名をAppにします。
    static List<Todo> todos = new ArrayList<>(); // Todoクラスの一覧を用意します。★変更
    static int nextId = 1; // 次に振る番号を1から始めます。★変更

    public static void main(String[] args) throws Exception { // main（実行開始地点）で例外を呼び出し元に渡せるようにします。
        todos.add(new Todo(nextId++, "牛乳を買う")); // 起動時のサンプルTodoを1件追加します。★変更
        Todo egg = new Todo(nextId++, "卵を買う"); // 起動時のサンプルTodoをもう1件作ります。★変更
        egg.setDone(true); // 卵を買うTodoを完了済みにします。★変更
        todos.add(egg); // 完了済みのサンプルTodoを一覧に追加します。★変更
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080番ポートでWebサーバーを用意します。
        server.createContext("/", exchange -> { // /（トップページ）への要求を受け取る処理を直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（URLの末尾部分）を取り出します。
            String method = exchange.getRequestMethod(); // 要求がGETかPOSTかを取り出します。
            String message; // 返す文字を入れる変数（値を置いておく箱）を用意します。
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 通常の応答をUTF-8のテキストとして指定します。
            if (path.equals("/add") && method.equals("POST")) { // POSTで送られたTodoを受け取ります。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // 送られた内容をUTF-8で読み取ります。
                String value = body.substring(5); // todo= の5文字を取り除きます。
                String title = URLDecoder.decode(value, StandardCharsets.UTF_8); // URL形式の日本語をタイトルに戻します。★変更
                if (!title.isEmpty()) { // 入力が空でないときだけ保存します。★変更
                    todos.add(new Todo(nextId, title)); // 番号とタイトルを持つTodoを一覧に追加します。★変更
                    nextId++; // 次に使う番号を1つ進めます。★変更
                } // 空でない入力を追加する処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // 戻り先をトップページに指定します。
                exchange.sendResponseHeaders(303, -1); // トップページへ戻る応答を送ります。
                exchange.close(); // この要求への応答を閉じます。
                return; // /addの処理をここで終えます。
            } else if (path.equals("/done") && method.equals("GET")) { // ★追加
                String query = exchange.getRequestURI().getQuery(); // ★追加
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加
                    try { // ★追加
                        int id = Integer.parseInt(query.substring(3)); // ★追加
                        for (Todo todo : todos) { // ★追加
                            if (todo.getId() == id) { // ★追加
                                todo.setDone(true); // ★追加
                                break; // ★追加
                            } // ★追加
                        } // ★追加
                    } catch (NumberFormatException e) { // ★追加
                    } // ★追加
                } // ★追加
                exchange.getResponseHeaders().set("Location", "/"); // ★追加
                exchange.sendResponseHeaders(303, -1); // ★追加
                exchange.close(); // ★追加
                return; // ★追加
            } else if (path.equals("/delete") && method.equals("GET")) { // ★追加
                String query = exchange.getRequestURI().getQuery(); // ★追加
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加
                    try { // ★追加
                        int id = Integer.parseInt(query.substring(3)); // ★追加
                        todos.removeIf(todo -> todo.getId() == id); // ★追加
                    } catch (NumberFormatException e) { // ★追加
                    } // ★追加
                } // ★追加
                exchange.getResponseHeaders().set("Location", "/"); // ★追加
                exchange.sendResponseHeaders(303, -1); // ★追加
                exchange.close(); // ★追加
                return; // ★追加
            } else if (path.equals("/")) { // トップページにフォームとTodo一覧を表示します。
                String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>MyTodo</title><style>body{max-width:640px;margin:24px auto;padding:0 16px;font-size:16px;}</style></head><body><h1>MyTodo</h1><form method='post' action='/add'><input name='todo'><button>追加</button></form>"; // ★変更
                if (todos.isEmpty()) { // ★追加
                    html += "<p>いま、やることはありません</p>"; // ★追加
                } else { // ★追加
                    html += "<ul>"; // ★追加
                    for (Todo todo : todos) { // 保存したTodoを1件ずつ取り出します。★変更
                        String mark = ""; // 完了済みの印を空で用意します。★変更
                        if (todo.isDone()) { // Todoが完了済みか確認します。★変更
                            mark = " ✔"; // 完了済みのTodoに印を付けます。★変更
                        } // 完了済みかどうかの確認はここまでです。★変更
                        html += "<li>" + todo.getTitle() + mark + " <a href='/done?id=" + todo.getId() + "'>完了</a> <a href='/delete?id=" + todo.getId() + "'>削除</a></li>"; // ★追加
                    } // TodoをHTMLに追加する処理を終えます。
                    html += "</ul>"; // HTMLの一覧を閉じます。
                } // ★追加
                html += "</body></html>"; // ★追加
                message = html; // 組み立てたHTMLを返す内容にします。
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8"); // トップページをUTF-8のHTMLとして指定します。
            } else { // どちらのパスにも当てはまらないときはこちらを使います。
                message = "ページが見つかりません"; // それ以外のパスに返す文字を入れます。
            } // パスによる振り分けはここまでです。
            byte[] body = message.getBytes("UTF-8"); // 文字をUTF-8のデータに変換します。
            exchange.sendResponseHeaders(200, body.length); // 成功を示す応答とデータの長さを送ります。
            exchange.getResponseBody().write(body); // 応答データをブラウザへ書き込みます。
            exchange.getResponseBody().close(); // 応答データの送信を終えます。
        }); // /への要求を受け取る設定はここまでです。
        server.start(); // Webサーバーの待ち受けを開始します。
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）"); // 起動したことを指定の日本語で表示します。
    } // mainの処理はここまでです。
} // Appクラスはここまでです。

class Todo { // 1件分のTodoの情報をまとめるクラスです。★変更
    private final int id; // Todoの番号を保存します。★変更
    private final String title; // Todoの内容を保存します。★変更
    private boolean done; // Todoが完了したかを保存します。★変更

    Todo(int id, String title) { // 番号と内容を受け取ってTodoを作ります。★変更
        this.id = id; // 受け取った番号を保存します。★変更
        this.title = title; // 受け取った内容を保存します。★変更
        this.done = false; // 作成時は未完了にします。★変更
    } // Todoを作る処理はここまでです。★変更

    int getId() { // Todoの番号を返します。★変更
        return id; // 保存している番号を返します。★変更
    } // 番号を返す処理はここまでです。★変更

    String getTitle() { // Todoの内容を返します。★変更
        return title; // 保存している内容を返します。★変更
    } // 内容を返す処理はここまでです。★変更

    boolean isDone() { // Todoが完了済みかを返します。★変更
        return done; // 保存している完了状態を返します。★変更
    } // 完了状態を返す処理はここまでです。★変更

    void setDone(boolean done) { // Todoの完了状態を変更します。★変更
        this.done = done; // 新しい完了状態を保存します。★変更
    } // 完了状態を変更する処理はここまでです。★変更
} // Todoクラスはここまでです。★変更