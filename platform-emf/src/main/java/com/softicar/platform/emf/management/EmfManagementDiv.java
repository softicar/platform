package com.softicar.platform.emf.management;

import com.softicar.platform.common.core.i18n.IDisplayString;
import com.softicar.platform.common.core.interfaces.IRefreshable;
import com.softicar.platform.common.core.user.CurrentBasicUser;
import com.softicar.platform.common.core.user.IBasicUser;
import com.softicar.platform.common.core.utils.CastUtils;
import com.softicar.platform.db.runtime.cache.DbTableRowCaches;
import com.softicar.platform.db.runtime.table.row.IDbTableRow;
import com.softicar.platform.db.sql.ISqlBooleanExpression;
import com.softicar.platform.dom.document.CurrentDomDocument;
import com.softicar.platform.dom.elements.DomDiv;
import com.softicar.platform.dom.elements.bar.DomActionBar;
import com.softicar.platform.dom.elements.button.DomButton;
import com.softicar.platform.dom.elements.button.popup.DomPopupButton;
import com.softicar.platform.dom.elements.checkbox.DomCheckbox;
import com.softicar.platform.dom.elements.popup.DomPopup;
import com.softicar.platform.dom.node.IDomNode;
import com.softicar.platform.dom.refresh.bus.IDomRefreshBusEvent;
import com.softicar.platform.dom.refresh.bus.IDomRefreshBusListener;
import com.softicar.platform.emf.EmfCssClasses;
import com.softicar.platform.emf.EmfI18n;
import com.softicar.platform.emf.EmfImages;
import com.softicar.platform.emf.EmfTestMarker;
import com.softicar.platform.emf.action.IEmfScopeAction;
import com.softicar.platform.emf.action.marker.EmfScopeActionMarker;
import com.softicar.platform.emf.attribute.field.bool.EmfBooleanInput;
import com.softicar.platform.emf.data.table.EmfDataTableDivBuilder;
import com.softicar.platform.emf.data.table.IEmfDataTableDiv;
import com.softicar.platform.emf.predicate.IEmfPredicate;
import com.softicar.platform.emf.table.IEmfTable;
import com.softicar.platform.emf.table.row.IEmfTableRow;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class EmfManagementDiv<R extends IEmfTableRow<R, P>, P, S> extends DomDiv implements IDomRefreshBusListener {

	private final IEmfTable<R, P, S> entityTable;
	private final S scopeEntity;
	private EmfManagementDataTable<R, P, S> dataTable;
	private IEmfDataTableDiv<R> tableDiv;
	private boolean showInactive;
	private Optional<IRefreshable> refreshable;
	private Optional<Set<R>> prefilteredEntities;
	private Optional<ISqlBooleanExpression<R>> additionalFilterExpression;
	private Consumer<EmfDataTableDivBuilder<R>> dataTableDivCustomizer;
	private ScopeActionBar scopeActionBar;
	private ActionBar actionBar;

	public EmfManagementDiv(IEmfTable<R, P, S> entityTable, S scopeEntity) {

		this(new EmfManagementDivBuilder<>(entityTable, scopeEntity));
	}

	protected EmfManagementDiv(EmfManagementDivBuilder<R, P, S> builder) {

		this.entityTable = Objects.requireNonNull(builder.getEntityTable());
		this.scopeEntity = Objects.requireNonNull(builder.getScopeEntity());
		this.dataTable = null;
		this.tableDiv = null;
		this.showInactive = false;
		this.prefilteredEntities = builder.getEntityFilter();
		this.additionalFilterExpression = builder.getAdditionalFilterExpression();
		this.dataTableDivCustomizer = builder.getDataTableDivCustomizer();
		this.scopeActionBar = new ScopeActionBar();
		this.actionBar = new ActionBar();
		this.refreshable = Optional.empty();

		setCssClass(EmfCssClasses.EMF_MANAGEMENT_DIV);
		appendChild(scopeActionBar);
		appendChild(actionBar);
		rebuildTable();
	}

	public IEmfTable<R, P, S> getTable() {

		return entityTable;
	}

	private void rebuildTable() {

		Optional//
			.ofNullable(tableDiv)
			.ifPresent(IDomNode::disappend);

		this.dataTable = new EmfManagementDataTable<>(entityTable, scopeEntity, showInactive)
			.setPrefilteredEntities(prefilteredEntities)
			.setAdditionalFilterExpression(additionalFilterExpression);
		this.tableDiv = new EmfManagementDataTableDivBuilder<>(entityTable, dataTable).setDataTableDivCustomizer(dataTableDivCustomizer).build();

		appendChild(tableDiv);
	}

	public EmfManagementDiv<R, P, S> setRefreshable(IRefreshable refreshable) {

		this.refreshable = Optional.of(refreshable);
		return this;
	}

	public IEmfDataTableDiv<R> getDataTableDiv() {

		return tableDiv;
	}

	@Override
	public void refresh(IDomRefreshBusEvent event) {

		if (event.isAnyObjectChanged(IDbTableRow.class)) {
			tableDiv.refresh();
			refreshable.ifPresent(IRefreshable::refresh);
		}
		if (isScopeChanged(event)) {
			this.scopeActionBar = replaceChild(new ScopeActionBar(), scopeActionBar);
			this.actionBar = replaceChild(new ActionBar(), actionBar);
		}
	}

	private boolean isScopeChanged(IDomRefreshBusEvent event) {

		return isScopeChanged(event, scopeEntity);
	}

	/**
	 * Determines whether the given scope, or one of its parent scopes, is
	 * changed according to the given event.
	 *
	 * @param event
	 *            the {@link IDomRefreshBusEvent} (never <i>null</i>)
	 * @param scope
	 *            the scope (may be <i>null</i>)
	 * @return <i>true</i> if the scope or one of its parent scopes is changed;
	 *         <i>false</i> otherwise
	 */
	static boolean isScopeChanged(IDomRefreshBusEvent event, Object scope) {

		// the set ends the loop if parent scopes form a cycle
		Set<Object> visitedScopes = new HashSet<>();
		while (scope != null && visitedScopes.add(scope)) {
			if (event.isChanged(scope)) {
				return true;
			}
			scope = CastUtils//
				.tryCast(scope, IEmfTableRow.class)
				.flatMap(row -> row.table().getScope(row))
				.orElse(null);
		}
		return false;
	}

	private void toggleShowInactive(boolean showInactive) {

		this.showInactive = showInactive;
		rebuildTable();
	}

	private DomPopup createNewEntityPopup() {

		return entityTable.getTableSpecialization().createNewTableRowPopup(scopeEntity);
	}

	// TODO This element will be appended even if there are no scope actions. This causes a vertical offset for all elements below.
	private class ScopeActionBar extends DomActionBar {

		public ScopeActionBar() {

			IBasicUser user = CurrentBasicUser.get();

			entityTable//
				.getScopeActions()
				.stream()
				.filter(action -> action.isAvailable(scopeEntity, user))
				.collect(Collectors.toList())
				.forEach(this::appendAction);
		}

		private void appendAction(IEmfScopeAction<S> action) {

			var button = new DomButton()//
				.setClickCallback(() -> action.handleClick(scopeEntity))
				.setIcon(action.getIcon())
				.setLabel(action.getTitle())
				.addMarker(new EmfScopeActionMarker(action));
			action.getConfirmationMessageSupplier(scopeEntity).ifPresent(button::setConfirmationMessageSupplier);
			appendChild(button);
		}
	}

	private class ActionBar extends DomActionBar {

		public ActionBar() {

			DomButton refreshButton = new DomButton()//
				.setClickCallback(this::invalidateCachesAndRefreshAll)
				.setIcon(EmfImages.REFRESH.getResource())
				.setLabel(EmfI18n.REFRESH);
			refreshButton.addMarker(EmfTestMarker.MANAGEMENT_TABLE_REFRESH_BUTTON);
			refreshButton.addCssClass(EmfCssClasses.EMF_MANAGEMENT_REFRESH_BUTTON);
			appendChild(refreshButton);

			DomPopupButton createButton = new DomPopupButton()//
				.setPopupFactory(() -> createNewEntityPopup())
				.setRetainOpen(false);
			createButton.setIcon(EmfImages.ENTITY_CREATE.getResource());
			createButton.setLabel(EmfI18n.CREATE);
			createButton.addMarker(EmfTestMarker.MANAGEMENT_TABLE_CREATE_BUTTON);
			createButton.addCssClass(EmfCssClasses.EMF_MANAGEMENT_CREATE_BUTTON);
			createButton.setEnabled(isCreationAllowed());
			createButton.setTitle(getCreationPredicateTitle());
			appendChild(createButton);
			if (entityTable.getEmfTableConfiguration().getDeactivationStrategy().isDeactivationSupported()) {
				appendActiveCheckbox();
			}
		}

		private void invalidateCachesAndRefreshAll() {

			DbTableRowCaches.invalidateAll();
			CurrentDomDocument.get().getRefreshBus().setAllChanged();
		}

		private boolean isCreationAllowed() {

			return entityTable.isCreationPossible(scopeEntity) && entityTable.isCreationAllowed(scopeEntity);
		}

		private IDisplayString getCreationPredicateTitle() {

			IEmfPredicate<S> creationPredicate = entityTable.getEmfTableConfiguration().getCreationPredicate();
			if (!creationPredicate.test(scopeEntity)) {
				return creationPredicate.getTitle();
			}
			return null;
		}

		private void appendActiveCheckbox() {

			DomCheckbox input = appendChild(
				new EmfBooleanInput(showInactive)//
					.setLabel(EmfI18n.SHOW_INACTIVE));
			input.addChangeCallback(() -> toggleShowInactive(input.isChecked()));
			input.addMarker(EmfTestMarker.MANAGEMENT_TABLE_SHOW_INACTIVE_CHECKBOX);
		}
	}
}
