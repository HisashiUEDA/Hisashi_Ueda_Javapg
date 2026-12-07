import com.sun.net.httpserver.HttpServer; // Java標準の簡易Webサーバーを使います。
import java.io.IOException; // ファイル操作で発生する例外を扱います。
import java.net.InetSocketAddress; // 待ち受けるポート番号を指定するために使います。
import java.net.URLEncoder; // URLクエリに入れる文字列を変換するために使います。
import java.net.URLDecoder; // URLで変換された文字を元に戻すために使います。
import java.nio.charset.StandardCharsets; // UTF-8で文字を扱うために使います。
import java.nio.file.Files; // ファイルの読み書きに使います。
import java.nio.file.Path; // 保存先のパスを表すために使います。
import java.sql.Connection; // SQLiteとの接続を保持します。
import java.sql.DriverManager; // JDBC接続を作成します。
import java.sql.PreparedStatement; // 値を設定したSQLを実行します。
import java.sql.ResultSet; // SQLの検索結果を読み取ります。
import java.sql.SQLException; // SQLで発生する例外を扱います。
import java.sql.Statement; // 値を含まないSQLを実行します。
import java.util.ArrayList; // Todoを順番に入れる一覧を作るために使います。
import java.util.List; // Todoの一覧を扱うために使います。

public class App { // このプログラムのクラス名をAppにします。
    static Connection connection; // SQLiteへの接続を保持します。

    static void initializeDatabase() throws SQLException, IOException { // DBへ接続し、必要なテーブルを準備します。
        connection = DriverManager.getConnection("jdbc:sqlite:todos.db"); // プロジェクト直下のファイルDBへ接続します。
        try (Statement statement = connection.createStatement()) { // 初期化SQLを実行します。
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS todos (id INTEGER PRIMARY KEY AUTOINCREMENT, done INTEGER NOT NULL DEFAULT 0, title TEXT NOT NULL, deadline TEXT NOT NULL DEFAULT '', category TEXT NOT NULL DEFAULT '')"); // Todoテーブルにカテゴリを追加して作成します。
            try { // category列が既にあるか確認します。
                statement.executeUpdate("ALTER TABLE todos ADD COLUMN category TEXT NOT NULL DEFAULT ''"); // 既存テーブルへカテゴリ列を追加します。
            } catch (SQLException e) { // 列が既に存在する場合は無視します。
            } // category列の確認を終えます。
            ResultSet versionResult = statement.executeQuery("PRAGMA user_version"); // CSV移行済みかを調べます。
            int version = versionResult.next() ? versionResult.getInt(1) : 0; // データベースの移行番号を読み取ります。
            versionResult.close(); // 移行番号の検索結果を閉じます。
            if (version == 0) { // 初回移行が済んでいないか確認します。
                importCsvIfPresent(); // 既存CSVがあれば一度だけDBへ取り込みます。
                statement.execute("PRAGMA user_version = 1"); // CSV移行済みとして記録します。
            } // 初回移行の処理はここまでです。
        } // 初期化SQLの処理を終えます。
    } // DB初期化メソッドを終えます。

    static void importCsvIfPresent() throws SQLException, IOException { // 既存CSVを初回だけDBへ取り込みます。
        Path csv = Path.of("todos.csv"); // 既存CSVの場所を指定します。
        if (!Files.exists(csv)) { // CSVが無いか確認します。
            return; // 無ければ取り込みません。
        } // CSVの有無の確認を終えます。
        try (PreparedStatement insert = connection.prepareStatement("INSERT OR IGNORE INTO todos (id, done, title) VALUES (?, ?, ?)")) { // Todo登録SQLを準備します。
            for (String line : Files.readAllLines(csv, StandardCharsets.UTF_8)) { // UTF-8でCSVの各行を読み込みます。
                String[] fields = line.split(",", 3); // id、完了状態、タイトルに分割します。
                if (fields.length != 3) { // 3項目そろっているか確認します。
                    continue; // 不正な行を取り込みません。
                } // 項目数の確認を終えます。
                try { // IDと完了状態を検査します。
                    int id = Integer.parseInt(fields[0]); // CSVからIDを読み取ります。
                    int done = Integer.parseInt(fields[1]); // CSVから完了状態を読み取ります。
                    String title = fields[2]; // CSVからタイトルを読み取ります。
                    if (title.length() >= 2 && title.startsWith("\"") && title.endsWith("\"")) { // 引用符で囲まれたタイトルか確認します。
                        title = title.substring(1, title.length() - 1).replace("\"\"", "\""); // タイトルをCSV形式から戻します。
                    } // タイトル変換を終えます。
                    insert.setInt(1, id); // IDをSQLへ設定します。
                    insert.setInt(2, done == 1 ? 1 : 0); // 完了状態をSQLへ設定します。
                    insert.setString(3, title); // タイトルをSQLへ設定します。
                    insert.executeUpdate(); // TodoをDBへ追加します。
                } catch (NumberFormatException e) { // 数値項目が不正な場合を処理します。
                    continue; // 不正な行を読み飛ばします。
                } // CSV行の取り込みを終えます。
            } // CSVの全行を処理します。
        } // CSV移行用SQLを閉じます。
    } // CSV移行メソッドを終えます。

    static List<Todo> getTodos() throws SQLException { // DBからTodo一覧を取得します。
        List<Todo> resultTodos = new ArrayList<>(); // 取得結果を入れる一覧を作ります。
        try (Statement statement = connection.createStatement(); // 検索SQLを実行します。
                ResultSet results = statement.executeQuery("SELECT id, done, title, deadline, category FROM todos ORDER BY id")) { // ID順に締め切り日を含めてTodoを検索します。
            while (results.next()) { // 検索結果を1件ずつ読み取ります。
                Todo todo = new Todo(results.getInt("id"), results.getString("title"), results.getString("deadline"), results.getString("category")); // DBのID、タイトル、締め切り日からTodoを作ります。
                todo.setDone(results.getInt("done") == 1); // DBの完了状態を設定します。
                resultTodos.add(todo); // Todoを一覧へ追加します。
            } // 検索結果の読み取りを終えます。
        } // 検索SQLと結果を閉じます。
        return resultTodos; // 取得した一覧を返します。
    } // Todo取得メソッドを終えます。

    static String todosToJson(List<Todo> todos) { // Todo一覧をJSON配列に変換します。
        StringBuilder json = new StringBuilder("["); // JSON配列の先頭を用意します。
        for (int index = 0; index < todos.size(); index++) { // Todoを順にJSONへ変換します。
            Todo todo = todos.get(index); // 変換するTodoを取り出します。
            if (index > 0) { // 2件目以降か確認します。
                json.append(","); // JSON要素の区切りを追加します。
            } // 区切り文字の処理を終えます。
            json.append("{\"title\":\"").append(escapeJson(todo.getTitle())).append("\",\"done\":").append(todo.isDone()).append("}"); // titleとdoneをJSONオブジェクトにします。
        } // Todo一覧の変換を終えます。
        return json.append("]").toString(); // JSON配列を閉じて文字列として返します。
    } // JSON変換メソッドを終えます。

    static String escapeJson(String value) { // JSON文字列内の特殊文字をエスケープします。
        StringBuilder escaped = new StringBuilder(); // エスケープ後の文字列を作ります。
        for (int index = 0; index < value.length(); index++) { // 文字列を1文字ずつ確認します。
            char character = value.charAt(index); // 現在の文字を取り出します。
            switch (character) { // JSONで特別な意味を持つ文字を判定します。
                case '"' -> escaped.append("\\\""); // 二重引用符をエスケープします。
                case '\\' -> escaped.append("\\\\"); // バックスラッシュをエスケープします。
                case '\b' -> escaped.append("\\b"); // バックスペースをエスケープします。
                case '\f' -> escaped.append("\\f"); // フォームフィードをエスケープします。
                case '\n' -> escaped.append("\\n"); // 改行をエスケープします。
                case '\r' -> escaped.append("\\r"); // 復帰をエスケープします。
                case '\t' -> escaped.append("\\t"); // タブをエスケープします。
                default -> { // その他の文字を処理します。
                    if (character < 0x20) { // JSONでそのまま書けない制御文字か確認します。
                        escaped.append(String.format("\\u%04x", (int) character)); // 制御文字をUnicode形式にします。
                    } else { // 通常の文字の場合はこちらです。
                        escaped.append(character); // 文字をそのまま追加します。
                    } // 制御文字かどうかの判定を終えます。
                } // その他の文字の処理を終えます。
            } // 特殊文字の処理を終えます。
        } // 文字列全体のエスケープを終えます。
        return escaped.toString(); // エスケープ済み文字列を返します。
    } // JSONエスケープメソッドを終えます。

    static void addTodo(String title, String deadline, String category) throws SQLException { // Todo、締め切り日、カテゴリをDBへ登録します。
        try (PreparedStatement insert = connection.prepareStatement("INSERT INTO todos (done, title, deadline, category) VALUES (0, ?, ?, ?)")) { // 登録SQLを準備します。
            insert.setString(1, title); // タイトルをSQLへ設定します。
            insert.setString(2, deadline); // 締め切り日をSQLへ設定します。
            insert.setString(3, category); // カテゴリをSQLへ設定します。
            insert.executeUpdate(); // TodoをDBへ登録します。
        } // 登録SQLを閉じます。
    } // Todo登録メソッドを終えます。

    static void completeTodo(int id) throws SQLException { // Todoの完了状態を切り替えます。
        try (PreparedStatement update = connection.prepareStatement("UPDATE todos SET done = CASE WHEN done = 1 THEN 0 ELSE 1 END WHERE id = ?")) { // 対象Todoの完了状態を反転するSQLを準備します。
            update.setInt(1, id); // 対象のIDを設定します。
            update.executeUpdate(); // DB上の完了状態を更新します。
        } // 更新SQLを閉じます。
    } // Todo完了メソッドを終えます。

    static void deleteTodo(int id) throws SQLException { // TodoをDBから削除します。
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM todos WHERE id = ?")) { // 削除SQLを準備します。
            delete.setInt(1, id); // 対象のIDを設定します。
            delete.executeUpdate(); // TodoをDBから削除します。
        } // 削除SQLを閉じます。
    } // Todo削除メソッドを終えます。

    static void deleteCompletedTodos() throws SQLException { // 完了済みTodoをDBから削除します。
        try (Statement statement = connection.createStatement()) { // 削除SQLを実行します。
            statement.executeUpdate("DELETE FROM todos WHERE done = 1"); // 完了済みTodoを削除します。
        } // 削除SQLを閉じます。
    } // 完了済みTodo削除メソッドを終えます。

    static void editTodo(int id, String title, String deadline, String category) throws SQLException { // 指定したTodoの内容、締め切り日、カテゴリを更新します。
        try (PreparedStatement update = connection.prepareStatement("UPDATE todos SET title = ?, deadline = ?, category = ? WHERE id = ?")) { // Todoの編集SQLを準備します。
            update.setString(1, title); // 新しいタイトルを設定します。
            update.setString(2, deadline); // 新しい締め切り日を設定します。
            update.setString(3, category); // 新しいカテゴリを設定します。
            update.setInt(4, id); // 対象のIDを設定します。
            update.executeUpdate(); // TodoのタイトルをDBで更新します。
        } // 更新SQLを閉じます。
    } // Todoタイトル更新メソッドを終えます。

    static String escapeHtml(String value) { // HTML属性内で使う文字列をエスケープします。
        return value.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;"); // HTMLで意味を持つ文字を変換します。
    } // HTMLエスケープメソッドを終えます。

    static String getSortFromQuery(String query) { // URLクエリから有効な並び替え条件を取得します。
        if (query != null) { // クエリがあるか確認します。
            for (String parameter : query.split("&")) { // クエリ項目を順に確認します。
                if (parameter.equals("sort=name")) { // 名前順か確認します。
                    return "name"; // 名前順を返します。
                }
                if (parameter.equals("sort=deadline")) { // 締め切り順か確認します。
                    return "deadline"; // 締め切り順を返します。
                }
            }
        }
        return "new"; // 未指定または無効な場合は新しい順を返します。
    } // 並び替え条件の取得を終えます。

    public static void main(String[] args) throws Exception { // main（実行開始地点）で例外を呼び出し元に渡せるようにします。
        initializeDatabase(); // 起動時にSQLiteへ接続し、DBを準備します。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080番ポートでWebサーバーを用意します。
        server.createContext("/api/todos", exchange -> { // Todo一覧をJSONで返すAPIを追加します。
            if (!exchange.getRequestMethod().equals("GET")) { // GET以外の要求か確認します。
                exchange.sendResponseHeaders(405, -1); // GET以外にはMethod Not Allowedを返します。
                exchange.close(); // API応答を閉じます。
                return; // API処理を終えます。
            } // HTTPメソッドの確認を終えます。
            try { // DB検索とJSON応答を処理します。
                byte[] body = todosToJson(getTodos()).getBytes(StandardCharsets.UTF_8); // Todo一覧をJSONにしてUTF-8へ変換します。
                exchange.getResponseHeaders().set("Content-Type", "application/json"); // JSONのContent-Typeを指定します。
                exchange.sendResponseHeaders(200, body.length); // 成功応答とデータ長を送ります。
                exchange.getResponseBody().write(body); // JSONデータを応答へ書き込みます。
            } catch (SQLException e) { // DB検索に失敗した場合を処理します。
                throw new IOException(e); // HTTPハンドラーが扱える入出力例外に変換します。
            } finally { // 成功・失敗にかかわらず応答を閉じます。
                exchange.close(); // API応答を閉じます。
            } // DB検索とJSON応答の処理を終えます。
        }); // Todo一覧APIの設定を終えます。
        server.createContext("/", exchange -> { // /（トップページ）への要求を受け取る処理を直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（URLの末尾部分）を取り出します。
            String method = exchange.getRequestMethod(); // 要求がGETかPOSTかを取り出します。
            String message; // 返す文字を入れる変数（値を置いておく箱）を用意します。
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 通常の応答をUTF-8のテキストとして指定します。
            if (path.equals("/add") && method.equals("POST")) { // POSTで送られたTodoを受け取ります。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // 送られた内容をUTF-8で読み取ります。
                String title = ""; // Todoのタイトルを初期化します。
                String deadline = ""; // 締め切り日を初期化します。
                String category = ""; // Todoのカテゴリを初期化します。
                String sort = "new"; // 戻り先の並び替え条件を初期化します。
                for (String item : body.split("&")) { // フォーム項目を分割します。
                    int separator = item.indexOf('='); // 項目名と値の区切りを探します。
                    if (separator < 0) { // 区切りが無ければ次へ進みます。
                        continue; // 次の項目へ進みます。
                    } // 区切りの確認を終えます。
                    String name = item.substring(0, separator); // 項目名を取り出します。
                    String value = URLDecoder.decode(item.substring(separator + 1), StandardCharsets.UTF_8); // 値をデコードします。
                    if (name.equals("todo")) { // Todoタイトル項目か確認します。
                        title = value; // タイトルを設定します。
                    } else if (name.equals("deadline")) { // 締め切り日項目か確認します。
                        deadline = value; // 締め切り日を設定します。
                    } else if (name.equals("category")) { // カテゴリ項目か確認します。
                        category = value; // カテゴリを設定します。
                    } else if (name.equals("sort")) { // 並び替え条件か確認します。
                        sort = value.equals("name") || value.equals("deadline") ? value : "new"; // 有効な並び替え条件だけを受け取ります。
                    } // フォーム項目の判定を終えます。
                } // フォーム項目の処理を終えます。
                if (!title.isEmpty()) { // 入力が空でないときだけ保存します。
                    try { // DB登録時のエラーを処理します。
                        addTodo(title, deadline, category); // Todo、締め切り日、カテゴリをSQLiteへ登録します。
                    } catch (SQLException e) { // DB登録に失敗した場合を処理します。
                        throw new IOException(e); // HTTPサーバーが扱える入出力例外に変換します。
                    } // DB登録処理を終えます。
                } // 空でない入力を追加する処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/?sort=" + sort); // 選択中の並び替えを保ってトップページへ戻します。
                exchange.sendResponseHeaders(303, -1); // トップページへ戻る応答を送ります。
                exchange.close(); // この要求への応答を閉じます。
                return; // /addの処理をここで終えます。
            } else if (path.equals("/done") && method.equals("GET")) { // ★追加
                String query = exchange.getRequestURI().getQuery(); // ★追加
                int id = -1; // 対象TodoのIDを初期化します。
                List<String> returnParameters = new ArrayList<>(); // 戻り先に引き継ぐ絞り込み条件を用意します。
                boolean returnToSearch = false;
                if (query != null) { // クエリがあるか確認します。
                    for (String parameter : query.split("&")) { // クエリ項目を分割します。
                        int separator = parameter.indexOf('=');
                        if (separator < 0) {
                            continue;
                        }
                        String name = URLDecoder.decode(parameter.substring(0, separator), StandardCharsets.UTF_8);
                        String value = URLDecoder.decode(parameter.substring(separator + 1), StandardCharsets.UTF_8);
                        if (name.equals("id")) {
                            try {
                                id = Integer.parseInt(value);
                            } catch (NumberFormatException e) {
                                id = -1;
                            }
                        } else if (name.equals("filter") && (value.equals("todo") || value.equals("done"))) {
                            returnParameters.add("filter=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                        } else if (name.equals("sort") && (value.equals("new") || value.equals("name") || value.equals("deadline"))) {
                            returnParameters.add("sort=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                        } else if (name.equals("category")) {
                            returnParameters.add("category=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                        } else if (name.equals("q") && !value.isEmpty()) {
                            returnParameters.add("q=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                            returnToSearch = true;
                        }
                    }
                }
                if (id >= 0) {
                    try {
                        completeTodo(id);
                    } catch (SQLException e) {
                        throw new IOException(e);
                    }
                }
                String returnUrl = returnParameters.isEmpty() ? "/" : (returnToSearch ? "/search?" : "/?") + String.join("&", returnParameters);
                exchange.getResponseHeaders().set("Location", returnUrl); // 現在の絞り込み・並び替え条件を保って戻ります。
                exchange.sendResponseHeaders(303, -1); // ★追加
                exchange.close(); // ★追加
                return; // ★追加
            } else if (path.equals("/delete") && method.equals("GET")) { // ★追加
                String query = exchange.getRequestURI().getQuery(); // ★追加
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加
                    try { // ★追加
                        int id = Integer.parseInt(query.substring(3)); // ★追加
                        deleteTodo(id); // 指定TodoをSQLiteから削除します。
                    } catch (NumberFormatException e) { // ★追加
                    } catch (SQLException e) { // DB削除に失敗した場合を処理します。
                        throw new IOException(e); // HTTPサーバーが扱える入出力例外に変換します。
                    } // ★追加
                } // ★追加
                exchange.getResponseHeaders().set("Location", "/"); // ★追加
                exchange.sendResponseHeaders(303, -1); // ★追加
                exchange.close(); // ★追加
                return; // ★追加
            } else if (path.equals("/delete-completed") && method.equals("POST")) { // 完了済みTodoの一括削除を受け取ります。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                List<String> returnParameters = new ArrayList<>();
                boolean returnToSearch = false;
                for (String item : body.split("&")) {
                    int separator = item.indexOf('=');
                    if (separator < 0) {
                        continue;
                    }
                    String name = URLDecoder.decode(item.substring(0, separator), StandardCharsets.UTF_8);
                    String value = URLDecoder.decode(item.substring(separator + 1), StandardCharsets.UTF_8);
                    if (name.equals("filter") && (value.equals("todo") || value.equals("done"))) {
                        returnParameters.add("filter=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                    } else if (name.equals("sort") && (value.equals("new") || value.equals("name") || value.equals("deadline"))) {
                        returnParameters.add("sort=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                    } else if (name.equals("category") && !value.isEmpty()) {
                        returnParameters.add("category=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                    } else if (name.equals("q") && !value.isEmpty()) {
                        returnParameters.add("q=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
                        returnToSearch = true;
                    }
                }
                try { // DB削除時のエラーを処理します。
                    deleteCompletedTodos(); // doneが1のTodoをすべて削除します。
                } catch (SQLException e) { // DB削除に失敗した場合を処理します。
                    throw new IOException(e); // HTTPサーバーが扱える入出力例外に変換します。
                } // DB削除処理を終えます。
                String returnUrl = returnParameters.isEmpty() ? "/" : (returnToSearch ? "/search?" : "/?") + String.join("&", returnParameters);
                exchange.getResponseHeaders().set("Location", returnUrl); // 現在の検索・絞り込み・並び替えを維持します。
                exchange.sendResponseHeaders(303, -1); // トップページへ戻る応答を送ります。
                exchange.close(); // この要求への応答を閉じます。
                return; // 一括削除処理をここで終えます。
            } else if (path.equals("/edit") && method.equals("POST")) { // 編集フォームの送信を受け取ります。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // フォーム送信内容をUTF-8で読み取ります。
                int id = -1; // 編集対象のIDを初期化します。
                String title = ""; // 新しいタイトルを初期化します。
                String deadline = ""; // 新しい締め切り日を初期化します。
                String category = ""; // 新しいカテゴリを初期化します。
                String sort = "new"; // 戻り先の並び替え条件を初期化します。
                for (String item : body.split("&")) { // フォーム項目を分割して確認します。
                    int separator = item.indexOf('='); // 項目名と値の区切り位置を探します。
                    if (separator < 0) { // 区切りが無ければ処理しません。
                        continue; // 次の項目へ進みます。
                    } // 区切りの確認を終えます。
                    String name = item.substring(0, separator); // 項目名を取り出します。
                    String value = URLDecoder.decode(item.substring(separator + 1), StandardCharsets.UTF_8); // 値をURL形式から戻します。
                    if (name.equals("id")) { // ID項目か確認します。
                        try { // IDを数値へ変換します。
                            id = Integer.parseInt(value); // IDを設定します。
                        } catch (NumberFormatException e) { // 数値でなければ無視します。
                            id = -1; // IDを無効な値にします。
                        } // ID変換を終えます。
                    } else if (name.equals("title")) { // タイトル項目か確認します。
                        title = value; // 新しいタイトルを設定します。
                    } else if (name.equals("deadline")) { // 締め切り日項目か確認します。
                        deadline = value; // 新しい締め切り日を設定します。
                    } else if (name.equals("category")) { // カテゴリ項目か確認します。
                        category = value; // 新しいカテゴリを設定します。
                    } else if (name.equals("sort")) { // 並び替え条件か確認します。
                        sort = value.equals("name") || value.equals("deadline") ? value : "new"; // 有効な並び替え条件だけを受け取ります。
                    } // フォーム項目の判定を終えます。
                } // フォーム項目の処理を終えます。
                if (id >= 0 && !title.isEmpty()) { // 有効なIDとタイトルか確認します。
                    try { // DB更新時のエラーを処理します。
                        editTodo(id, title, deadline, category); // 指定Todoの内容、締め切り日、カテゴリを更新します。
                    } catch (SQLException e) { // DB更新に失敗した場合を処理します。
                        throw new IOException(e); // HTTPサーバーが扱える入出力例外に変換します。
                    } // DB更新処理を終えます。
                } // 編集処理を終えます。
                exchange.getResponseHeaders().set("Location", "/?sort=" + sort); // 選択中の並び替えを保ってトップページへ戻します。
                exchange.sendResponseHeaders(303, -1); // トップページへ戻る応答を送ります。
                exchange.close(); // この要求への応答を閉じます。
                return; // /editの処理をここで終えます。
            } else if (path.equals("/") || path.equals("/search")) { // トップページまたは検索URLにフォームとTodo一覧を表示します。
                String sort = getSortFromQuery(exchange.getRequestURI().getQuery()); // 現在選択されている並び替えを読み取ります。
                String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>MyTodo</title><style>body{max-width:1100px;margin:24px auto;padding:0 16px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;background:#f7f8fa;color:#222;}h1{margin-bottom:16px;color:#80D2E8;}form{display:flex;gap:8px;margin-bottom:16px;}input[name='todo'],input[name='title'],input[name='category']{flex:1;min-width:0;box-sizing:border-box;padding:10px 12px;border:1px solid #ccc;border-radius:6px;font-size:16px;}input[type='date']{box-sizing:border-box;padding:9px 10px;border:1px solid #ccc;border-radius:6px;}button{padding:10px 16px;border:0;border-radius:6px;background:#2563eb;color:#fff;font-weight:bold;cursor:pointer;}button:hover{background:#1d4ed8;}.filters{display:flex;gap:8px;margin-bottom:16px}.filters a{padding:6px 10px;border-radius:6px;background:#fff;border:1px solid #d1d5db;color:#374151;text-decoration:none}.filters a.active{background:#2563eb;border-color:#2563eb;color:#fff}.search-reset{display:inline-block;margin:-8px 0 16px;padding:6px 10px;border-radius:6px;background:#fff;border:1px solid #d1d5db;color:#374151;text-decoration:none;}ul{list-style:none;padding:0;margin:16px 0;}li{display:flex;flex-wrap:wrap;align-items:center;gap:8px;margin-bottom:8px;padding:12px 14px;border:1px solid #e5e7eb;border-radius:8px;background:#fff;box-shadow:0 1px 2px rgba(0,0,0,.04);}li a{margin-left:auto;padding:6px 8px;border-radius:5px;background:#e8efff;color:#1d4ed8;text-decoration:none;}li a+a{margin-left:4px;background:#fee2e2;color:#b91c1c;}p{color:#555;}</style></head><body><h1>MyTodo</h1><form method='post' action='/add'><input type='hidden' name='sort' value='" + sort + "'><input name='todo' placeholder='Todoを入力' style='flex:4 1 420px'><input type='date' name='deadline'><button type='button' onclick=\"this.form.elements['deadline'].value=''\" style='background:#6b7280'>締切なし</button><input name='category' placeholder='カテゴリ' style='flex:0 1 170px;min-width:140px'><button type='button' onclick=\"this.form.elements['category'].value=''\" style='background:#6b7280'>カテゴリなし</button><button>追加</button></form>"; // Todo入力を広く、カテゴリ欄を短くした追加フォームを表示します。
                List<Todo> allTodos; // DBから取得した全Todo一覧を入れます。
                html = html.replace("<meta charset='UTF-8'>", "<meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1'>")
                    .replace("</style>", "@media(max-width:700px){body{max-width:none;width:auto;margin:16px 0;padding:0 12px;box-sizing:border-box}h1{font-size:28px}form{flex-wrap:wrap;align-items:center}form input[name='todo']{flex:1 1 100%!important;width:100%}form input[name='title']{flex:1 1 100%!important;width:100%}form input[name='category']{flex:0 1 150px!important;min-width:130px!important}.filters{flex-wrap:wrap;gap:6px}.filters a{flex:0 1 auto}li{align-items:flex-start;padding:10px}li form{flex:1 1 100%!important;width:100%}li>a{margin-left:0}li>a+a{margin-left:0}button{padding:9px 11px}.search-reset{margin-top:-6px}}</style>");
                try { // DB検索時のエラーを処理します。
                    allTodos = getTodos(); // SQLiteから全Todo一覧を取得します。
                } catch (SQLException e) { // DB検索に失敗した場合を処理します。
                    throw new IOException(e); // HTTPサーバーが扱える入出力例外に変換します。
                } // DB検索処理を終えます。

                String filter = "all"; // 表示するTodoの絞り込み条件を用意します。
                String keyword = ""; // 検索キーワードを初期化します。
                String categoryFilter = ""; // カテゴリ絞り込み条件を初期化します。
                String query = exchange.getRequestURI().getQuery(); // URLのクエリ文字列を取り出します。
                if (query != null) { // クエリがあるか確認します。
                    String[] parameters = query.split("&"); // 複数のクエリを項目ごとに分割します。
                    for (String parameter : parameters) { // クエリ項目を1件ずつ確認します。
                        if (parameter.equals("filter=todo")) { // 未完了だけか確認します。
                            filter = "todo"; // 未完了だけ表示する条件にします。
                        } else if (parameter.equals("filter=done")) { // 完了だけか確認します。
                            filter = "done"; // 完了だけ表示する条件にします。
                        } else if (parameter.startsWith("q=")) { // 検索キーワードか確認します。
                            keyword = URLDecoder.decode(parameter.substring(2), StandardCharsets.UTF_8); // q=の後をUTF-8でデコードします。
                        } else if (parameter.startsWith("category=")) { // カテゴリ絞り込みか確認します。
                            categoryFilter = URLDecoder.decode(parameter.substring(9), StandardCharsets.UTF_8); // category=の後をUTF-8でデコードします。
                        } // クエリ項目の確認を終えます。
                    } // クエリ項目の処理を終えます。
                } // クエリの読み取りを終えます。

                html += "<form method='get' action='/search'>";
                html += filter.equals("all") ? "" : "<input type='hidden' name='filter' value='" + filter + "'>";
                html += "<input type='hidden' name='sort' value='" + sort + "'>";
                html += categoryFilter.isEmpty() ? "" : "<input type='hidden' name='category' value='" + escapeHtml(categoryFilter) + "'>";
                html += "<input name='q' value='" + escapeHtml(keyword) + "'> <button>検索</button></form>";
                if (!keyword.isEmpty()) {
                    String resetPath = categoryFilter.isEmpty() ? "/?" : "/search?category=" + URLEncoder.encode(categoryFilter, StandardCharsets.UTF_8) + "&";
                    String resetFilter = filter.equals("all") ? "" : "filter=" + filter + "&";
                    html += "<a class='search-reset' href='" + resetPath + resetFilter + "sort=" + sort + "'>検索解除</a>";
                }

                List<Todo> todos = new ArrayList<>(); // 絞り込み後のTodo一覧を用意します。
                for (Todo todo : allTodos) { // 全Todoを1件ずつ確認します。
                    boolean matchesFilter = filter.equals("all")
                            || (filter.equals("todo") && !todo.isDone())
                            || (filter.equals("done") && todo.isDone()); // 現在の完了フィルターに一致するか確認します。
                    boolean matchesKeyword = keyword.isEmpty() || todo.getTitle().contains(keyword); // タイトルに検索語が含まれるか確認します。
                    boolean matchesCategory = categoryFilter.isEmpty() || todo.getCategory().equals(categoryFilter); // カテゴリが絞り込み条件に一致するか確認します。
                    if (matchesFilter && matchesKeyword && matchesCategory) { // 完了、検索語、カテゴリのすべてに一致するか確認します。
                        todos.add(todo); // 一致したTodoを絞り込み一覧へ追加します。
                    } // 絞り込み条件の処理を終えます。
                } // 全Todoの絞り込みを終えます。

                if (sort.equals("name")) { // 名前順ソートか確認します。
                    todos.sort((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle())); // タイトルのアルファベット順でソートします。
                } else if (sort.equals("deadline")) { // 締め切り日順ソートか確認します。
                    todos.sort((a, b) -> {
                        String firstDeadline = a.getDeadline();
                        String secondDeadline = b.getDeadline();
                        if (firstDeadline.isEmpty()) {
                            return secondDeadline.isEmpty() ? Integer.compare(a.getId(), b.getId()) : 1;
                        }
                        if (secondDeadline.isEmpty()) {
                            return -1;
                        }
                        int deadlineOrder = firstDeadline.compareTo(secondDeadline);
                        return deadlineOrder != 0 ? deadlineOrder : Integer.compare(a.getId(), b.getId());
                    }); // 締め切り日が早い順にし、未設定は最後に並べます。
                } else { // 新しい順ソートの場合はこちらです。
                    todos.sort((a, b) -> b.getId() - a.getId()); // IDの降順でソートします。
                } // ソート処理を終えます。

                html += "<nav class='filters'>"; // 絞り込み切り替えを開始します。
                String filterQuery = filter.equals("todo") ? "filter=todo" : filter.equals("done") ? "filter=done" : ""; // 現在のフィルターをクエリへ変換します。
                String sortQuery = sort.equals("name") ? "sort=name" : sort.equals("deadline") ? "sort=deadline" : "sort=new"; // 現在の並び替えをクエリへ変換します。
                String listPath = keyword.isEmpty() ? "/" : "/search";
                String keywordPart = keyword.isEmpty() ? "" : "q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + "&";
                String categoryPart = categoryFilter.isEmpty() ? "" : "category=" + URLEncoder.encode(categoryFilter, StandardCharsets.UTF_8) + "&";
                String contextQuery = keywordPart + categoryPart;
                html += "<a class='" + (filter.equals("todo") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + "filter=todo&" + sortQuery + "'>未完了だけ</a>"; // 検索語、カテゴリ、並び順を保って未完了だけに絞ります。
                html += "<a class='" + (filter.equals("done") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + "filter=done&" + sortQuery + "'>完了だけ</a>"; // 検索語、カテゴリ、並び順を保って完了だけに絞ります。
                html += "<a class='" + (filter.equals("all") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + sortQuery + "'>全部</a>"; // 検索語、カテゴリ、並び順を保って全件を表示します。
                html += "</nav>"; // 絞り込み切り替えを終了します。

                html += "<nav class='filters'>"; // 並び替え切り替えを開始します。
                String filterPart = filterQuery.isEmpty() ? "" : filterQuery + "&"; // フィルター条件を並び替えURLへ組み立てます。
                html += "<a class='" + (sort.equals("new") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + filterPart + "sort=new'>新しい順</a>"; // 新しい順へのリンクを追加します。
                html += "<a class='" + (sort.equals("name") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + filterPart + "sort=name'>名前順</a>"; // 名前順へのリンクを追加します。
                html += "<a class='" + (sort.equals("deadline") ? "active" : "") + "' href='" + listPath + "?" + contextQuery + filterPart + "sort=deadline'>締切が早い順</a>"; // 締め切り日が早い順へのリンクを追加します。
                html += "</nav>"; // 並び替え切り替えを終了します。

                html += "<nav class='filters'>"; // カテゴリ絞り込みを開始します。
                html += "<a class='" + (categoryFilter.isEmpty() ? "active" : "") + "' href='" + listPath + "?" + keywordPart + filterPart + sortQuery + "'>すべてのカテゴリ</a>"; // 検索語、完了フィルター、並び順を保って全カテゴリを表示します。
                List<String> categories = new ArrayList<>(); // 表示するカテゴリ一覧を用意します。
                for (Todo todo : allTodos) { // 全Todoからカテゴリを確認します。
                    String category = todo.getCategory(); // Todoのカテゴリを取り出します。
                    if (!category.isEmpty() && !categories.contains(category)) { // 空でなく重複しないカテゴリか確認します。
                        categories.add(category); // カテゴリ一覧へ追加します。
                    } // カテゴリの重複確認を終えます。
                } // カテゴリ一覧の作成を終えます。
                for (String category : categories) { // カテゴリごとにリンクを作ります。
                    html += "<a class='" + (categoryFilter.equals(category) ? "active" : "") + "' href='/search?" + keywordPart + filterPart + sortQuery + "&category=" + URLEncoder.encode(category, StandardCharsets.UTF_8) + "'>" + escapeHtml(category) + "</a>"; // 検索語、完了フィルター、並び順を保ちます。
                } // カテゴリリンクの作成を終えます。
                html += "</nav>"; // カテゴリ絞り込みを終了します。

                if (todos.isEmpty()) { // 一覧が空か確認します。
                    html += "<p>いま、やることはありません</p>"; // ★追加
                } else { // ★追加
                    html += "<ul>"; // ★追加
                    for (Todo todo : todos) { // 保存したTodoを1件ずつ取り出します。★変更
                        html += "<li>"; // Todo項目のliタグを開始します。
                        html += "<form method='post' action='/edit' style='display:flex;flex:1 1 420px;flex-wrap:wrap;gap:8px;min-width:0;margin-bottom:0;'>"; // そのTodo専用の編集フォームを作ります。
                        html += "<input type='hidden' name='id' value='" + todo.getId() + "'>"; // 編集対象のIDをフォームへ設定します。
                        html += "<input type='hidden' name='sort' value='" + sort + "'>"; // 選択中の並び替え条件をフォームへ設定します。
                        html += "<input name='title' value='" + escapeHtml(todo.getTitle()) + "' style='flex:4 1 320px;min-width:180px'>"; // Todoタイトルを広く入力できる欄を表示します。
                        html += "<input type='date' name='deadline' value='" + escapeHtml(todo.getDeadline()) + "'>"; // 締め切り日を編集する欄を表示します。
                        html += "<button type='button' onclick=\"this.form.elements['deadline'].value=''\" style='background:#6b7280'>締切なし</button>"; // 締め切り日を空に戻すボタンを表示します。
                        html += "<input name='category' value='" + escapeHtml(todo.getCategory()) + "' placeholder='カテゴリ' style='flex:0 1 170px;min-width:140px'>"; // 短いカテゴリ名が収まる幅で編集欄を表示します。
                        html += "<button type='button' onclick=\"this.form.elements['category'].value=''\" style='background:#6b7280'>カテゴリなし</button>"; // カテゴリを空に戻すボタンを表示します。
                        html += "<button type='submit'>編集</button>"; // タイトル、締め切り日、カテゴリを更新するボタンを表示します。
                        html += "</form>"; // 編集フォームを閉じます。
                        String doneQuery = "id=" + todo.getId() + "&" + filterPart + sortQuery + (categoryFilter.isEmpty() ? "" : "&category=" + URLEncoder.encode(categoryFilter, StandardCharsets.UTF_8)) + (keyword.isEmpty() ? "" : "&q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)); // 完了状態を切り替えた後も検索条件を維持します。
                        html += (todo.isDone() ? " ✔" : "") + " <a href='/done?" + doneQuery + "'>完了</a> <a href='/delete?id=" + todo.getId() + "'>削除</a></li>"; // 完了・削除リンクを表示してliを閉じます。
                    } // TodoをHTMLに追加する処理を終えます。
                    html += "</ul>"; // HTMLの一覧を閉じます。
                } // ★追加
                int completedCount = 0; // 完了済みのTodo件数を数える箱を用意します。
                for (Todo todo : todos) { // Todo一覧を1件ずつ確認します。
                    if (todo.isDone()) { // Todoが完了済みか確認します。
                        completedCount++; // 完了済みなら件数を1増やします。
                    } // 完了済みかどうかの確認を終えます。
                } // Todo一覧の件数確認を終えます。
                html += "<p>" + todos.size() + "件中" + completedCount + "件　完了</p>"; // 件数と完了件数を表示します。
                html += "<form method='post' action='/delete-completed' onsubmit='return confirm(\"完了済みのTodoをすべて削除しますか？\")'>";
                html += filter.equals("all") ? "" : "<input type='hidden' name='filter' value='" + filter + "'>";
                html += "<input type='hidden' name='sort' value='" + sort + "'>";
                html += categoryFilter.isEmpty() ? "" : "<input type='hidden' name='category' value='" + escapeHtml(categoryFilter) + "'>";
                html += keyword.isEmpty() ? "" : "<input type='hidden' name='q' value='" + escapeHtml(keyword) + "'>";
                html += "<button type='submit' style='background:#dc2626'>完了済みを一括削除</button></form>"; // 条件を維持して完了済みTodoを一括削除するボタンを追加します。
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
    private final String deadline; // Todoの締め切り日を保存します。
    private boolean done; // Todoが完了したかを保存します。★変更
    private final String category; // Todoのカテゴリを保存します。★追加

    Todo(int id, String title, String deadline, String category) { // 番号、内容、締め切り日、カテゴリを受け取ってTodoを作ります。★変更
        this.id = id; // 受け取った番号を保存します。★変更
        this.title = title; // 受け取った内容を保存します。★変更
        this.deadline = deadline; // 受け取った締め切り日を保存します。
        this.done = false; // 作成時は未完了にします。★変更
        this.category = category; // 受け取ったカテゴリを保存します。★追加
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

    String getDeadline() { // Todoの締め切り日を返します。
        return deadline; // 保存している締め切り日を返します。
    } // 締め切り日を返す処理はここまでです。

    String getCategory() { // Todoのカテゴリを返します。★追加
        return category; // 保存しているカテゴリを返します。★追加
    } // カテゴリを返す処理はここまでです。★追加
} // Todoクラスはここまでです。★変更