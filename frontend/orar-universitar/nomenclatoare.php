<?php
/** Paginile pentru săli, grupe, discipline, cadre didactice și utilizatori. */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

/** Numele pe care backend-ul îl pune în locul a ceea ce s-a șters. */
const ORAR_NEDETERMINAT = 'Nedeterminat';

/**
 * Descrierea fiecărei pagini. Câmp: nume în API => [eticheta, tip, opțiuni].
 * Tipuri: text (obligatoriu), optional, email, numar (min, max), lista (valoare => text), parola.
 * Limitele sunt cele din DTO-urile backend-ului.
 */
function orar_nomenclatoare() {
	$cicluri = array( 'Licenta' => 'Licență', 'Master' => 'Master' );
	return array(
		'orar-sali'       => array(
			'titlu'  => 'Săli',
			'adauga' => 'Adaugă sală',
			'cale'   => '/api/sali',
			'nume'   => 'numeSala',
			'campuri' => array(
				'numeSala'   => array( 'Numele sălii', 'text', 100 ),
				'capacitate' => array( 'Capacitate', 'numar', array( 1, 1000 ) ),
				'cladire'    => array( 'Clădire', 'optional', 100 ),
			),
		),
		'orar-grupe'      => array(
			'titlu'  => 'Grupe',
			'adauga' => 'Adaugă grupă',
			'cale'   => '/api/grupe',
			'nume'   => 'codGrupa',
			'campuri' => array(
				'codGrupa'    => array( 'Codul grupei', 'text', 20 ),
				'anStudiu'    => array( 'An de studiu', 'numar', array( 1, 6 ) ),
				'cicluStudii' => array( 'Ciclu', 'lista', $cicluri ),
			),
		),
		'orar-discipline' => array(
			'titlu'  => 'Discipline',
			'adauga' => 'Adaugă disciplină',
			'cale'   => '/api/discipline',
			'nume'   => 'nume',
			'nota'   => 'Cursul, seminarul și laboratorul aceleiași materii se adaugă separat.',
			'campuri' => array(
				'nume'        => array( 'Denumire', 'text', 200 ),
				'tip'         => array( 'Tip', 'lista', array( 'Curs' => 'Curs', 'Seminar' => 'Seminar', 'Laborator' => 'Laborator' ) ),
				'cicluStudii' => array( 'Ciclu', 'lista', $cicluri ),
				'departament' => array( 'Departament', 'optional', 100 ),
			),
		),
		'orar-cadre'      => array(
			'titlu'  => 'Cadre didactice',
			'adauga' => 'Adaugă cadru didactic',
			'cale'   => '/api/cadre',
			'nume'   => 'nume',
			'nota'   => 'Aceștia sunt profesorii care apar în orar. Un cont de autentificare se creează separat, la Utilizatori.',
			'campuri' => array(
				'nume'        => array( 'Nume', 'text', 150 ),
				'email'       => array( 'E-mail', 'email', 150 ),
				'functie'     => array( 'Funcție', 'optional', 100 ),
				'departament' => array( 'Departament', 'optional', 100 ),
			),
		),
		'orar-utilizatori' => array(
			'titlu'      => 'Utilizatori',
			'adauga'     => 'Adaugă utilizator',
			'cale'       => '/api/utilizatori',
			'nume'       => 'username',
			'doar_admin' => true,
			'modifica'   => array( 'Schimbă parola', '/parola', array( 'parola' ) ), // text, rută, câmpuri
			'nota'       => 'Conturi pentru backend-ul de orar, diferite de cele din WordPress. Secretarul și administratorul pot modifica orarul; profesorul poate doar să îl consulte.',
			'campuri'    => array(
				'username' => array( 'Utilizator', 'text', 50, 3 ),
				'parola'   => array( 'Parolă', 'parola', 72, 8 ),
				'rol'      => array( 'Rol', 'lista', array( 'PROFESOR' => 'Profesor', 'SECRETAR' => 'Secretar', 'ADMIN' => 'Administrator' ) ),
			),
		),
	);
}

add_action(
	'admin_menu',
	function () {
		foreach ( orar_nomenclatoare() as $pagina => $n ) {
			add_submenu_page( 'orar-administrare', $n['titlu'], $n['titlu'], ORAR_DREPT, $pagina, 'orar_pagina_nomenclator' );
		}
	},
	11
);

/* ---------- Acțiuni ---------- */

/** Nomenclatorul din care vine formularul trimis. */
function orar_nomenclator_post() {
	$n = orar_nomenclatoare()[ orar_post( 'pagina' ) ] ?? null;
	if ( ! $n ) {
		wp_die( 'Pagină necunoscută.', 400 );
	}
	return $n;
}

/** Câmpurile formularului: toate la adăugare; la modificare, doar cele permise de backend. */
function orar_campuri_formular( $n, $nou ) {
	return $nou || empty( $n['modifica'] ) ? $n['campuri'] : array_intersect_key( $n['campuri'], array_flip( $n['modifica'][2] ) );
}

add_action(
	'admin_post_orar_nom_salveaza',
	function () {
		orar_verifica( 'orar_nom_salveaza' );
		$n    = orar_nomenclator_post();
		$corp = array();
		$id   = orar_post( 'id' );
		foreach ( orar_campuri_formular( $n, '' === $id ) as $camp => $c ) {
			$valoare = orar_post( $camp );
			if ( 'parola' === $c[1] ) {
				// Exact cum a fost scrisă: sanitizarea i-ar putea schimba caracterele.
				// phpcs:ignore WordPress.Security.NonceVerification.Missing, WordPress.Security.ValidatedSanitizedInput
				$valoare = isset( $_POST[ $camp ] ) && is_string( $_POST[ $camp ] ) ? wp_unslash( $_POST[ $camp ] ) : '';
			} elseif ( '' === $valoare ) {
				$valoare = null;
			} elseif ( 'numar' === $c[1] ) {
				$valoare = (int) $valoare;
			}
			$corp[ $camp ] = $valoare;
		}
		$rezultat = $id
			? orar_api( 'PUT', $n['cale'] . '/' . rawurlencode( $id ) . ( $n['modifica'][1] ?? '' ), $corp )
			: orar_api( 'POST', $n['cale'], $corp );
		if ( is_wp_error( $rezultat ) ) {
			unset( $corp['parola'] ); // valorile se păstrează pentru formular, parola niciodată
			orar_inapoi( 'error', $rezultat->get_error_message(), array( 'editeaza' => $id ? rawurlencode( $id ) : 'nou' ), $corp );
		}
		orar_goleste_cache(); // numele apar și în orarul public
		orar_inapoi( 'success', isset( $corp[ $n['nume'] ] ) ? ( $id ? 'Modificat: ' : 'Adăugat: ' ) . $corp[ $n['nume'] ] . '.' : 'Parola a fost schimbată.' );
	}
);

add_action(
	'admin_post_orar_nom_sterge',
	function () {
		orar_verifica( 'orar_nom_sterge' );
		$n = orar_nomenclator_post();
		$rezultat = orar_api( 'DELETE', $n['cale'] . '/' . rawurlencode( orar_post( 'id' ) ) );
		if ( is_wp_error( $rezultat ) ) {
			orar_inapoi( 'error', $rezultat->get_error_message() );
		}
		orar_goleste_cache(); // în orarul public apare acum „Nedeterminat”
		orar_inapoi( 'success', 'Șters.' );
	}
);

/* ---------- Pagini ---------- */

function orar_pagina_nomenclator() {
	$n = orar_nomenclatoare()[ orar_get( 'page' ) ];
	// Fără rol ADMIN nu oferim butonul de adăugare. Backend-ul refuză oricum cererea.
	$permis = empty( $n['doar_admin'] ) || 'ADMIN' === orar_rol();

	list( $autentificat, $valori ) = orar_antet( $n['titlu'], $permis ? $n['adauga'] : '' );
	if ( $autentificat ) {
		if ( ! empty( $n['nota'] ) ) {
			echo '<p>' . esc_html( $n['nota'] ) . '</p>';
		}
		if ( ! $permis ) {
			echo '<div class="notice notice-warning"><p>Doar un cont ADMIN din backend poate administra utilizatorii.</p></div>';
		} elseif ( orar_get( 'editeaza' ) && orar_poate_modifica() ) {
			orar_nomenclator_formular( $n, orar_get( 'editeaza' ), $valori );
		} else {
			orar_nomenclator_lista( $n );
		}
	}
	echo '</div>';
}

function orar_nomenclator_lista( $n ) {
	$date = orar_api( 'GET', $n['cale'] );
	if ( is_wp_error( $date ) ) {
		orar_eroare( $date );
		return;
	}
	usort(
		$date,
		function ( $a, $b ) use ( $n ) {
			return strnatcasecmp( remove_accents( (string) $a[ $n['nume'] ] ), remove_accents( (string) $b[ $n['nume'] ] ) );
		}
	);
	$conturi  = ! empty( $n['doar_admin'] );
	$modifica = orar_poate_modifica();
	$coloane = array_filter(
		$n['campuri'],
		function ( $c ) {
			return 'parola' !== $c[1];
		}
	);

	echo '<table class="wp-list-table widefat striped"><thead><tr>';
	foreach ( $coloane as $c ) {
		echo '<th scope="col">' . esc_html( $c[0] ) . '</th>';
	}
	echo ( $modifica ? '<th scope="col">Acțiuni</th>' : '' ) . '</tr></thead><tbody>';
	if ( ! $date ) {
		echo '<tr><td colspan="' . ( count( $coloane ) + 1 ) . '">Lista este goală.</td></tr>';
	}
	foreach ( $date as $rand ) {
		echo '<tr>';
		foreach ( $coloane as $camp => $c ) {
			$v = (string) ( $rand[ $camp ] ?? '' );
			$v = 'lista' === $c[1] ? ( $c[2][ $v ] ?? $v ) : $v;
			echo '<td>' . esc_html( '' === $v ? '–' : $v ) . '</td>';
		}
		if ( ! $modifica ) {
			echo '</tr>';
			continue;
		}
		$nume        = (string) $rand[ $n['nume'] ];
		$nedeterminat = ! $conturi && ORAR_NEDETERMINAT === $nume; // rezervat de backend, nu se modifică
		echo '<td>';
		if ( ! $nedeterminat ) {
			echo '<a class="button button-small" href="' . esc_url( orar_adresa( array( 'editeaza' => $rand['id'] ) ) ) . '">' . esc_html( $n['modifica'][0] ?? 'Modifică' ) . '</a> ';
		}
		if ( ! $conturi || get_transient( orar_cheie( 'cont' ) ) !== $nume ) { // propriul cont nu se poate șterge
			$intrebare = 'Ștergi definitiv „' . $nume . '”?' . ( $conturi || $nedeterminat ? '' : ' În activitățile din orar care îl folosesc va apărea „' . ORAR_NEDETERMINAT . '”.' );
			orar_formular_post( 'orar_nom_sterge', 'style="display:inline" data-intrebare="' . esc_attr( $intrebare ) . '" onsubmit="return confirm(this.dataset.intrebare)"' );
			echo '<input type="hidden" name="id" value="' . esc_attr( $rand['id'] ) . '"><button class="button button-small button-link-delete">Șterge</button></form>';
		}
		echo '</td>';
		echo '</tr>';
	}
	echo '</tbody></table>';
}

function orar_nomenclator_formular( $n, $id, $valori ) {
	$nou   = 'nou' === $id;
	$titlu = $n['adauga'];
	if ( ! $nou ) {
		$date = orar_api( 'GET', $n['cale'] );
		if ( is_wp_error( $date ) ) {
			orar_eroare( $date );
			return;
		}
		$rand = array_column( $date, null, 'id' )[ $id ] ?? null;
		if ( ! $rand ) {
			orar_eroare( new WP_Error( 'orar_404', 'Înregistrarea nu mai există.' ) );
			return;
		}
		$valori = $valori ?? $rand;
		$titlu  = ( $n['modifica'][0] ?? 'Modifică' ) . ': ' . $rand[ $n['nume'] ];
	}
	$valori = is_array( $valori ) ? $valori : array();

	echo '<h2>' . esc_html( $titlu ) . '</h2>';
	orar_formular_post( 'orar_nom_salveaza' );
	echo '<input type="hidden" name="id" value="' . esc_attr( $nou ? '' : $id ) . '"><table class="form-table">';
	foreach ( orar_campuri_formular( $n, $nou ) as $camp => $c ) {
		if ( 'lista' === $c[1] ) {
			orar_camp_select( $camp, $c[0], $c[2], $valori );
			continue;
		}
		$lungime = 'numar' === $c[1] ? '' : ' class="regular-text" maxlength="' . (int) $c[2] . '"' . ( isset( $c[3] ) ? ' minlength="' . (int) $c[3] . '"' : '' );
		$atribute = array(
			'text'     => 'required type="text" autocomplete="off"' . $lungime,
			'optional' => 'type="text"' . $lungime,
			'email'    => 'type="email"' . $lungime,
			'parola'   => 'required type="password" autocomplete="new-password"' . $lungime,
			'numar'    => 'numar' === $c[1] ? 'required type="number" min="' . (int) $c[2][0] . '" max="' . (int) $c[2][1] . '"' : '',
		);
		$eticheta = $c[0] . ( isset( $c[3] ) ? ' (minimum ' . (int) $c[3] . ' caractere)' : '' ) . ( in_array( $c[1], array( 'optional', 'email' ), true ) ? ' (opțional)' : '' );
		orar_camp_text( $camp, $eticheta, $atribute[ $c[1] ], $valori );
	}
	echo '</table><p class="submit"><button class="button button-primary">Salvează</button> <a class="button" href="' . esc_url( orar_adresa() ) . '">Renunță</a></p></form>';
}
