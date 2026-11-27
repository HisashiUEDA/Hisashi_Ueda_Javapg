public class Items { // クラス（プログラムをまとめる単位）の名前です。
    public static void main(String[] args) { // main（実行開始地点）から処理が始まります。
        String[] todos = {"牛乳を買う", "卵を買う", "パンを買う","野菜を買う"}; // String[]（文字列をまとめて入れる箱）にTodoを3件入れます。
        boolean[] done = {true, false, false, false}; // boolean[]（trueかfalseで状態を持つ配列）で、1件目だけ済みにします。
        for (int i = 0; i < todos.length; i++) { 
             if (!todos[i].isEmpty()) {// for文（同じ処理を繰り返す命令）で、i（順番を数える数字）が件数より小さい間、1件ずつ処理します。
            System.out.println("<li>" + (done[i] ? "[済] " : "") + todos[i] + "</li>"); // done[i]がtrueなら、Todoの前に[済]を付けます。
             }
        } // for文の繰り返しはここまでです。
    } // mainの処理はここまでです。
} // Itemsクラスはここまでです。